package com.loggym.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.FakeUserPreferences
import com.loggym.data.local.LogGymDatabase
import com.loggym.domain.logic.*
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.*

/** UX-FB-35: as leituras de que as estatísticas partem, no SQLite real. */
@RunWith(AndroidJUnit4::class)
class StatisticsDataTest {
    private lateinit var db: LogGymDatabase
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var exercises: ExerciseRepositoryImpl
    private var now = Instant.parse("2026-12-21T12:00:00Z")
    private val clock = object : Clock() {
        override fun instant() = now
        override fun getZone(): ZoneId = ZoneOffset.UTC
        override fun withZone(zone: ZoneId): Clock = this
    }
    private var workout = 0L; private var press = 0L; private var row = 0L; private var other = 0L

    @Before fun setup() = runBlocking {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), LogGymDatabase::class.java).build()
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock)
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao())
        sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, FakeUserPreferences())
        val plan = plans.createPlan("Plano"); plans.setActivePlan(plan); workout = plans.addWorkout(plan, "A")
        press = create("Supino", MuscleParticipations(mapOf(MuscleGroup.CHEST to 100, MuscleGroup.TRICEPS to 30), MuscleGroup.CHEST))
        row = create("Remada", MuscleParticipations(mapOf(MuscleGroup.LATS to 100, MuscleGroup.UPPER_BACK to 50, MuscleGroup.BICEPS to 50), MuscleGroup.LATS))
        other = create("Outro", MuscleParticipations.of(MuscleGroup.CHEST))
        plans.addExerciseToWorkout(workout, press, reps(3)); plans.addExerciseToWorkout(workout, row, reps(2))
        Unit
    }
    @After fun close() = db.close()

    private fun reps(sets: Int) = ExerciseTarget.Repetitions(sets, 8, 12, Duration.ofSeconds(60))
    private suspend fun create(name: String, muscles: MuscleParticipations) =
        (exercises.createCustom(ExerciseDraft(name, muscles)) as SaveExerciseResult.Saved).exerciseId
    private suspend fun start(): Session { assertTrue(sessions.startSession(workout) is StartSessionResult.Started); return sessions.observeDraft().first()!! }
    private suspend fun done(set: SessionSet, kg: Double = 50.0) = sessions.saveSetAndSetCompleted(set.id, SetValues(kg, 10), true)
    private suspend fun performed() = sessions.observePerformedExercises().first()

    @Test fun onlyCompletedSetsOfFinishedWorkoutsAreRead() = runBlocking {
        val first = start()
        done(first.exercises[0].sets[0], 50.0); done(first.exercises[0].sets[1], 52.5)
        assertTrue(performed().isEmpty()); assertTrue(sessions.observePlannedExercises().first().isEmpty())
        sessions.finishSession(first.id, partial = true)
        val only = performed().single()
        assertEquals(listOf(first.id, press, "Supino", 3, 12, true), listOf(only.sessionId, only.exerciseId, only.name, only.targetSets, only.repMax, only.isPartial))
        assertEquals(first.exercises[0].plannedId, only.plannedId); assertEquals(first.startedAt, only.startedAt)
        assertEquals(listOf(50.0, 52.5), only.sets.map { it.weightKg })
        assertEquals(listOf(press, row), sessions.observePlannedExercises().first().map { it.exercise.exerciseId })
        assertEquals(setOf(first.id), sessions.observePlannedExercises().first().map { it.sessionId }.toSet())
        // Mesma leitura pelo detalhe do treino e pela consulta de um exercício só.
        assertEquals(sessions.observeSession(first.id).first()!!.performedExercises(), performed())
        assertEquals(performed(), sessions.getPerformedExercise(press, TrackingType.WEIGHT_REPS))
        assertTrue(sessions.getPerformedExercise(press, TrackingType.TIME).isEmpty() && sessions.getPerformedExercise(row, TrackingType.WEIGHT_REPS).isEmpty())
        // Finalizar apaga as séries pendentes; se alguma restasse, também não contaria.
        db.openHelper.writableDatabase.execSQL("UPDATE session_sets SET is_completed = 0 WHERE weight_kg = 50.0")
        assertEquals(listOf(52.5), sessions.getPerformedExercise(press, TrackingType.WEIGHT_REPS).single().sets.map { it.weightKg })
    }

    /** Plano e divisão do treino ficam com ele: renomear, trocar de plano ativo ou excluir não muda de onde veio. */
    @Test fun originSurvivesRenamingAndDeletingThePlan() = runBlocking {
        val session = start(); done(session.exercises[0].sets[0]); sessions.finishSession(session.id)
        val plan = plans.observeActivePlan().first()!!
        val kept = performed().single().origin
        assertEquals(listOf(plan.id, "Plano", workout, "A", plan.workouts.single().color), listOf(kept.planId, kept.planName, kept.workoutId, kept.workoutName, kept.color))
        plans.renamePlan(plan.id, "Novo nome"); assertEquals(kept, performed().single().origin)
        assertEquals("Novo nome" to PlanStatus.ACTIVE, TrainingOrigins.options(performed(), plans.observePlans().first()).single().let { it.name to it.status })
        plans.deletePlan(plan.id); assertEquals(kept, performed().single().origin)
        assertEquals("Plano" to PlanStatus.DELETED, TrainingOrigins.options(performed(), plans.observePlans().first()).single().let { it.name to it.status })
    }

    /** Classificação atual enquanto o exercício existe; depois de excluído, a que foi gravada no treino. */
    @Test fun musclesFollowTheCatalogAndSurviveDeletion() = runBlocking {
        val session = start(); done(session.exercises[0].sets[0]); sessions.finishSession(session.id)
        exercises.update(press, ExerciseDraft("Supino novo", MuscleParticipations.of(MuscleGroup.TRICEPS)))
        assertEquals(MuscleGroup.TRICEPS, performed().single().muscles.primary); assertEquals("Supino", performed().single().name)
        assertEquals(MuscleGroup.TRICEPS, sessions.observePlannedExercises().first().first().exercise.muscles.primary)
        db.openHelper.writableDatabase.apply { execSQL("DELETE FROM workout_exercises WHERE exercise_id = $press"); execSQL("DELETE FROM exercises WHERE id = $press") }
        val kept = sessions.getPerformedExercise(press, TrackingType.WEIGHT_REPS).single()
        assertEquals(press, kept.exerciseId); assertNotEquals(MuscleParticipations.NONE, kept.muscles)
        assertEquals(MuscleGroup.CHEST, sessions.getPlannedExercises(session.id).first().muscles.primary)
    }

    /** UX-FB-60: as duas classificações saem da mesma leitura; mudar a participação hoje não apaga a do dia, nem no treino, nem no previsto, nem na meta. */
    @Test fun recordedMusclesKeepWhatWasValidOnTheDay() = runBlocking {
        val before = MuscleParticipations(mapOf(MuscleGroup.CHEST to 100, MuscleGroup.TRICEPS to 30), MuscleGroup.CHEST); val now = MuscleParticipations.of(MuscleGroup.TRICEPS)
        val session = start(); done(session.exercises[0].sets[0]); sessions.finishSession(session.id)
        exercises.update(press, ExerciseDraft("Supino", now))
        assertEquals(now to before, performed().single().let { it.muscles to it.recordedMuscles })
        assertEquals(now to before, sessions.observePlannedExercises().first().first().let { it.exercise.muscles to it.recordedMuscles })
        assertEquals(now to before, plans.observePlanVersions().first().minBy { it.startedAt }.exercises.first().let { it.muscles to it.recordedMuscles })
        val data = com.loggym.ui.statistics.StatisticsData(sessions.observeHistory().first(), performed(), sessions.observePlannedExercises().first(), plans.observePlanVersions().first(), WeekStart.MONDAY, MuscleHierarchy.NATIVE)
        for ((mode, expected) in listOf(MuscleClassification.CURRENT to now, MuscleClassification.RECORDED to before)) data.copy(classification = mode).classified().let {
            assertEquals(listOf(expected, expected, expected), listOf(it.performed.single().muscles, it.planned.first().exercise.muscles, it.planVersions.minBy { v -> v.startedAt }.exercises.first().muscles))
            assertEquals(data.performed.single().sets, it.performed.single().sets) }
    }

    /** Um treino sem a cópia do previsto (anterior à 0.9.2) fica sem dado, e não com zero. */
    @Test fun oldWorkoutHasNoPlannedData() = runBlocking {
        val session = start(); done(session.exercises[0].sets[0]); sessions.finishSession(session.id)
        db.openHelper.writableDatabase.apply { execSQL("UPDATE session_exercises SET planned_id = NULL"); execSQL("DELETE FROM session_planned_exercises") }
        val result = PlanAdherence.ofPeriod(PlanPeriod.THIS_WEEK, sessions.observeHistory().first(), sessions.observePlannedExercises().first(), performed(),
            MuscleHierarchy.NATIVE, LocalDate.of(2026, 12, 21), ZoneOffset.UTC)
        assertNull(result.total); assertEquals(1, result.sessionsWithoutData)
    }

    @Test fun swappedAndSkippedExercisesReachTheAdherence() = runBlocking {
        val session = start()
        sessions.replaceSessionExercise(session.id, session.exercises[0].id, other, reps(3))
        sessions.observeDraft().first()!!.exercises.single { it.exerciseId == other }.sets.forEach { done(it) }
        sessions.finishSession(session.id)
        val result = PlanAdherence.ofPeriod(PlanPeriod.THIS_WEEK, sessions.observeHistory().first(), sessions.observePlannedExercises().first(), performed(),
            MuscleHierarchy.NATIVE, LocalDate.of(2026, 12, 21), ZoneOffset.UTC)
        assertEquals(PlannedCount(5, 3), result.total)
        assertEquals(listOf(ExerciseSwap("Supino", "Outro", 1)), result.swaps); assertEquals(listOf(SkippedExercise("Remada", 1, 1)), result.skipped)
    }

    /** O número da aba Músculos é o mesmo que o filtro do Histórico mostra, em todos os grupos. */
    @Test fun muscleTotalsMatchTheHistoryFilterForEveryGroup() = runBlocking {
        repeat(3) { index ->
            val session = start()
            session.exercises.forEach { exercise -> exercise.sets.take(index + 1).forEach { done(it) } }
            sessions.finishSession(session.id, partial = index == 1); now = now.plus(Duration.ofDays(1))
        }
        val today = LocalDate.of(2026, 12, 23)
        val statistics = MuscleStatistics(performed(), PlanTargets(plans.observePlanVersions().first(), ZoneOffset.UTC), MuscleHierarchy.NATIVE, today, ZoneOffset.UTC)
        val history = sessions.observeHistory().first(); val totals = sessions.observeHistoryExercises().first()
        var trained = 0
        for (window in StatisticsWindow.entries) for (group in MuscleGroup.entries) {
            val range = window.range(today)
            val filtered = HistoryFilter(HistoryPeriod.CUSTOM, range.start, range.endInclusive, group, includePartials = true).apply(history, totals, today, ZoneOffset.UTC)
            val total = statistics.detail(group, window).total.total
            assertEquals("$window $group", 0, filtered.equivalentSets.compareTo(total)); if (total.signum() > 0) trained++
        }
        assertEquals(6 * StatisticsWindow.entries.size, trained)
        assertEquals(0, java.math.BigDecimal(3).compareTo(statistics.detail(MuscleGroup.CHEST, StatisticsWindow.DAYS_7).overview.planned))
    }
}
