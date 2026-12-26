package com.loggym.demo

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.data.backup.BackupEngine
import com.loggym.data.local.FullLibrary
import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.NativeExerciseSeedCallback
import com.loggym.data.preferences.DataStoreUserPreferencesRepository
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.data.repository.MuscleGroupRepositoryImpl
import com.loggym.data.repository.PlanRepositoryImpl
import com.loggym.data.repository.SessionRepositoryImpl
import com.loggym.domain.backup.BackupMode
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.logic.SetValues
import com.loggym.domain.logic.SideValues
import com.loggym.domain.model.*
import com.loggym.domain.repository.ExerciseDraft
import com.loggym.domain.repository.PersistedPreferences
import com.loggym.domain.repository.SaveExerciseResult
import com.loggym.domain.repository.SaveMuscleGroupResult
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.time.*
import java.util.UUID
import kotlin.random.Random

/**
 * Gera um backup de demonstração (formato público vigente) com histórico realista de Push/Pull/Legs,
 * usando os próprios repositórios e o motor de backup do app. Não roda na suíte normal.
 *
 * Uso: LOGGYM_DEMO_OUT=caminho/arquivo.loggym [LOGGYM_DEMO_END=2026-12-15] [LOGGYM_DEMO_WEEKS=8]
 *      ./gradlew testDebugUnitTest --tests com.loggym.demo.DemoBackupGenerator
 *
 * Com LOGGYM_LOAD_OUT gera também a massa de carga: um ano com várias versões do plano (UX-FB-40), período sem plano e
 * treinos com todo tipo de ajuste.
 */
@RunWith(AndroidJUnit4::class)
class DemoBackupGenerator {
    private class MutableClock(var now: Instant) : Clock() {
        override fun getZone(): ZoneId = ZoneId.of("America/Sao_Paulo")
        override fun withZone(zone: ZoneId?): Clock = this
        override fun instant(): Instant = now
    }

    /** Carga inicial (kg) por exercício nativo do template e incremento a cada 2 semanas. */
    private fun base(name: String): Pair<Double, Double> = with(name.lowercase()) {
        when {
            contains("supino reto") -> 50.0 to 2.5
            contains("supino inclinado") -> 18.0 to 2.0
            contains("desenvolvimento") -> 16.0 to 2.0
            contains("elevação lateral") -> 8.0 to 1.0
            contains("tríceps") -> 25.0 to 2.5
            contains("puxada") -> 45.0 to 2.5
            contains("remada curvada") -> 40.0 to 2.5
            contains("remada baixa") -> 45.0 to 2.5
            contains("crucifixo inverso") -> 6.0 to 1.0
            contains("rosca") -> 20.0 to 2.0
            contains("agachamento") -> 60.0 to 5.0
            contains("leg press") -> 120.0 to 10.0
            contains("stiff") -> 50.0 to 5.0
            contains("flexora") -> 35.0 to 2.5
            contains("panturrilha") -> 50.0 to 5.0
            else -> 20.0 to 2.5
        }
    }

    /** Banco, preferências e repositórios reais em arquivos temporários, com o relógio controlado. */
    private class Env(start: Instant) {
        val context = ApplicationProvider.getApplicationContext<Context>()
        private val name = "demo-${UUID.randomUUID()}.db"
        val clock = MutableClock(start)
        private val coordinator = PersistenceCoordinator()
        private val db = Room.databaseBuilder(context, LogGymDatabase::class.java, name).addCallback(FullLibrary.Callback()).addCallback(NativeExerciseSeedCallback()).build()
        private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        private val store = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(scope = scope) {
            File(context.filesDir, "$name.preferences_pb")
        }
        val preferences = DataStoreUserPreferencesRepository(store, coordinator)
        val plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock, coordinator)
        val exercises = ExerciseRepositoryImpl(db, db.exerciseDao(), coordinator, clock = clock)
        val groups = MuscleGroupRepositoryImpl(db, { it.key }, coordinator)
        val sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, preferences, coordinator)

        suspend fun export(out: String) {
            val file = BackupEngine(context, db, preferences, coordinator, clock).export(UUID.randomUUID().toString(), BackupMode.FULL)
            File(out).apply { parentFile?.mkdirs() }.also { file.copyTo(it, overwrite = true) }
            file.delete()
        }

        fun close() {
            db.close(); context.deleteDatabase(name); scope.cancel()
            File(context.filesDir, "$name.preferences_pb").delete()
        }
    }

    /** Conclui as séries pendentes do exercício, pelos lados quando é unilateral. */
    private suspend fun Env.perform(exercise: SessionExercise, week: Long, random: Random, limit: Int = Int.MAX_VALUE) {
        val (start, step) = base(exercise.name)
        exercise.sets.take(limit).forEachIndexed { index, set ->
            clock.now = clock.now.plusSeconds(45L + exercise.target.rest.seconds + random.nextInt(40))
            val weight = start + step * (week / 4)
            val reps = ((exercise.target.repMax ?: 12) - index + random.nextInt(-1, 2)).coerceAtLeast(1)
            val seconds = (exercise.target.durationSeconds ?: 30) + random.nextInt(-5, 16)
            val timed = exercise.trackingType == TrackingType.TIME
            if (exercise.isUnilateral) SetSide.entries.forEach { side ->
                check(sessions.confirmSide(set.id, side, if (timed) SideValues(durationSeconds = seconds) else SideValues(weight, reps)))
            } else sessions.saveSetAndSetCompleted(set.id, if (timed) SetValues(durationSeconds = seconds) else SetValues(weight, reps), true)
        }
    }

    @Test fun generateLoad(): Unit = runBlocking {
        val out = System.getenv("LOGGYM_LOAD_OUT")
        assumeTrue("Defina LOGGYM_LOAD_OUT para gerar o arquivo.", !out.isNullOrBlank())
        val zone = ZoneId.of("America/Sao_Paulo")
        val end = System.getenv("LOGGYM_DEMO_END")?.let(LocalDate::parse) ?: LocalDate.now(zone).minusDays(1)
        val first = end.minusWeeks(52)
        val random = Random(7)
        val env = Env(first.atTime(7, 0).atZone(zone).toInstant())
        with(env) { try {
            preferences.replace(PersistedPreferences(UserSettings(), true))
            val group = (groups.create("Pegada", MuscleGroup.FOREARMS) as SaveMuscleGroupResult.Saved).id
            suspend fun exercise(name: String, muscle: MuscleGroupId, type: TrackingType = TrackingType.WEIGHT_REPS, unilateral: Boolean = false) =
                (exercises.createCustom(ExerciseDraft(name, MuscleParticipations(mapOf(muscle to 100), muscle), trackingType = type, isUnilateral = unilateral)) as SaveExerciseResult.Saved).exerciseId
            val grip = exercise("Pegada com anilha", group, TrackingType.TIME)
            val row = exercise("Remada unilateral no cabo QA", MuscleGroup.LATS, unilateral = true)
            val spare = exercise("Puxada neutra QA", MuscleGroup.LATS)
            val ppl = plans.createFromTemplate("ppl", activate = true)
            suspend fun workouts(plan: Long) = plans.observePlan(plan).first()!!.workouts
            suspend fun backSets(sets: List<Int>) = workouts(ppl)[1].exercises.filter { it.exercise.muscles.primary?.let { m -> m == MuscleGroup.BACK || (m as? MuscleGroup)?.parent == MuscleGroup.BACK } == true }
                .zip(sets).forEach { (item, count) -> plans.updateWorkoutExercise(item.id, (item.target as ExerciseTarget.Repetitions).copy(targetSets = count)) }
            var other = 0L
            // Semana em que cada mudança do plano acontece, sempre numa segunda-feira de manhã.
            val changes = mapOf<Int, suspend () -> Unit>(
                8 to { backSets(listOf(5, 5, 5)) },
                16 to { backSets(listOf(3, 3, 2)) },
                24 to { other = plans.createFromTemplate("upper_lower", activate = true) },
                // Excluir o plano ativo deixa duas semanas sem plano, com a versão dele guardada.
                32 to { plans.deletePlan(other) },
                34 to { plans.setActivePlan(ppl) },
                40 to { plans.addExerciseToWorkout(workouts(ppl)[1].id, row, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(60)))
                    plans.addExerciseToWorkout(workouts(ppl)[1].id, grip, ExerciseTarget.Timed(2, 30, Duration.ofSeconds(60))) },
                48 to { backSets(listOf(4, 3, 3)) },
            )
            val done = HashSet<Int>()
            var count = 0; var sets = 0
            for (day in generateSequence(first) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }) {
                val week = ((day.toEpochDay() - first.toEpochDay()) / 7).toInt()
                clock.now = day.atTime(8, 0).atZone(zone).toInstant()
                changes[week]?.let { if (day.dayOfWeek == DayOfWeek.MONDAY && done.add(week)) it() }
                if (day.dayOfWeek !in setOf(DayOfWeek.MONDAY, DayOfWeek.TUESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY) || random.nextInt(100) < 18) continue
                val plan = plans.observeActivePlan().first() ?: continue
                clock.now = day.atTime(18 + random.nextInt(3), random.nextInt(60)).atZone(zone).toInstant()
                check(sessions.startSession(plan.workouts[count % plan.workouts.size].id) is StartSessionResult.Started)
                val id = sessions.observeDraft().first()!!.id
                suspend fun draft() = sessions.observeDraft().first()!!
                val partial = count % 19 == 7
                when {
                    count % 11 == 3 -> sessions.replaceSessionExercise(id, draft().exercises[0].id, spare, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(60)))
                    count % 13 == 5 -> sessions.addExerciseToSession(id, spare, ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(60)))
                    count % 17 == 6 -> sessions.addSet(draft().exercises[0].id)
                }
                val planned = draft().exercises
                planned.forEachIndexed { index, item -> when {
                    partial && index >= 2 -> Unit
                    count % 9 == 4 && index == planned.lastIndex -> Unit
                    else -> perform(item, week.toLong(), random, if (count % 15 == 9 && index == 1) 1 else Int.MAX_VALUE)
                } }
                if (count % 10 == 2) sessions.setExerciseNote(planned[0].id, "Carga boa, subir na próxima. Treino $count")
                sets += draft().completedSetCount
                clock.now = clock.now.plusSeconds(120)
                check(sessions.finishSession(id, partial) == FinishSessionResult.Finished); count++
            }
            clock.now = end.atTime(22, 0).atZone(zone).toInstant()
            export(out)
            val versions = plans.observePlanVersions().first()
            println("CARGA: $count treinos, $sets séries, ${versions.size} versões, $first a $end -> $out")
            versions.forEach { println("  ${it.planName} ${it.startedAt.atZone(zone).toLocalDate()}..${it.endedAt?.atZone(zone)?.toLocalDate()} ${it.totalSets} séries") }
        } finally { close() } }
    }

    @Test fun generate(): Unit = runBlocking {
        val out = System.getenv("LOGGYM_DEMO_OUT")
        assumeTrue("Defina LOGGYM_DEMO_OUT para gerar o arquivo.", !out.isNullOrBlank())
        val zone = ZoneId.of("America/Sao_Paulo")
        val end = System.getenv("LOGGYM_DEMO_END")?.let(LocalDate::parse) ?: LocalDate.now(zone).minusDays(1)
        val weeks = System.getenv("LOGGYM_DEMO_WEEKS")?.toInt() ?: 8
        val random = Random(42)
        val env = Env(end.minusWeeks(weeks.toLong()).atTime(7, 0).atZone(zone).toInstant())
        with(env) { try {
            preferences.replace(PersistedPreferences(UserSettings(), true))
            val planId = plans.createFromTemplate("ppl", activate = true)
            val workouts = plans.observePlan(planId).first()!!.workouts
            // Seg/Qua/Sex, alternando Push → Pull → Legs; algumas faltas para o histórico parecer real.
            val days = generateSequence(end.minusWeeks(weeks.toLong())) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }
                .filter { it.dayOfWeek in setOf(DayOfWeek.MONDAY, DayOfWeek.WEDNESDAY, DayOfWeek.FRIDAY) }
                .filter { random.nextInt(100) >= 8 }.toList()
            days.forEachIndexed { index, day ->
                val workout = workouts[index % workouts.size]
                val week = (day.toEpochDay() - days.first().toEpochDay()) / 7
                clock.now = day.atTime(18 + random.nextInt(3), random.nextInt(60)).atZone(zone).toInstant()
                sessions.startSession(workout.id)
                val draft = sessions.observeDraft().first()!!
                draft.exercises.forEach { exercise ->
                    val (start, step) = base(exercise.name)
                    val weight = start + step * (week / 2)
                    exercise.sets.forEachIndexed { setIndex, set ->
                        clock.now = clock.now.plusSeconds(60L + exercise.target.rest.seconds + random.nextInt(40))
                        if (exercise.trackingType == TrackingType.TIME) {
                            val goal = exercise.target.durationSeconds ?: 30
                            sessions.saveSetAndSetCompleted(set.id, SetValues(durationSeconds = goal + random.nextInt(-5, 16)), true)
                        } else {
                            val min = exercise.target.repMin ?: 8; val max = exercise.target.repMax ?: 12
                            // Repetições caem um pouco nas últimas séries; semana nova de carga começa no mínimo.
                            val reps = (max - setIndex - (if (week % 2 == 0L) 1 else 0) + random.nextInt(-1, 2)).coerceIn(min - 1, max)
                            sessions.saveSetAndSetCompleted(set.id, SetValues(weight, reps), true)
                        }
                    }
                }
                clock.now = clock.now.plusSeconds(120)
                check(sessions.finishSession(draft.id) == FinishSessionResult.Finished)
            }
            export(out)
            println("DEMO: ${days.size} treinos de ${days.first()} a ${days.last()} -> $out")
        } finally { close() } }
    }
}
