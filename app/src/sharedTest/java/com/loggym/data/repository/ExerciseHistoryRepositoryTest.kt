package com.loggym.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.data.local.*
import com.loggym.data.local.entity.*
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.*

@RunWith(AndroidJUnit4::class)
class ExerciseHistoryRepositoryTest {
    private lateinit var db: LogGymDatabase
    private lateinit var repository: SessionRepositoryImpl
    private val date = Instant.parse("2026-01-01T12:00:00Z")
    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), LogGymDatabase::class.java).build()
        repository = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), Clock.systemUTC(), com.loggym.FakeUserPreferences())
    }
    @After fun close() { db.close() }
    private suspend fun record(exerciseId: Long, type: TrackingType = TrackingType.WEIGHT_REPS,
        status: SessionStatus = SessionStatus.COMPLETED, occurrences: Int = 1, at: Instant = date): Long {
        val dao = db.sessionDao()
        val session = dao.insertSession(SessionEntity(status = status, sourcePlanId = null, planName = "Plano antigo",
            sourceWorkoutId = null, workoutName = "Divisão antiga", startedAt = at,
            finishedAt = if (status == SessionStatus.COMPLETED) at.plusSeconds(90) else null))
        repeat(occurrences) { index ->
            val ex = dao.insertSessionExercise(SessionExerciseEntity(sessionId = session, exerciseId = exerciseId,
                exerciseName = "Mesmo nome", muscleGroups = emptySet(), position = index * 3,
                targetSets = 2, repMin = if (type == TrackingType.TIME) null else 0,
                repMax = if (type == TrackingType.TIME) null else 10, trackingType = type,
                targetDurationSeconds = if (type == TrackingType.TIME) 45 else null, restSeconds = 37))
            dao.insertSet(SessionSetEntity(sessionExerciseId = ex, position = 0, weightKg = if (type == TrackingType.TIME) null else 0.0,
                reps = if (type == TrackingType.TIME) null else 0, durationSeconds = if (type == TrackingType.TIME) 45 else null, isCompleted = true))
            dao.insertSet(SessionSetEntity(sessionExerciseId = ex, position = 4, weightKg = null, reps = null, isCompleted = true))
        }
        return session
    }
    private suspend fun noted(exerciseId: Long, note: String?, at: Instant = date, status: SessionStatus = SessionStatus.COMPLETED,
        workout: String = "Push"): Pair<Long, Long> {
        val dao = db.sessionDao()
        val session = dao.insertSession(SessionEntity(status = status, sourcePlanId = null, planName = "P", sourceWorkoutId = null,
            workoutName = workout, startedAt = at, finishedAt = if (status == SessionStatus.COMPLETED) at.plusSeconds(90) else null))
        val ex = dao.insertSessionExercise(SessionExerciseEntity(sessionId = session, exerciseId = exerciseId, exerciseName = "Supino",
            muscleGroups = emptySet(), position = 0, targetSets = 1, repMin = 8, repMax = 12, restSeconds = 60, note = note))
        return session to ex
    }

    /** UX-FB-24: só anotações não vazias da mesma identidade em treinos concluídos, da mais recente para a mais antiga. */
    @Test fun exerciseNotesComeFromCompletedSessionsOfTheSameIdentityNewestFirst() = runBlocking {
        val old = noted(42, "Ombro incomodou", at = date, workout = "Push A")
        noted(42, null, at = date.plusSeconds(60)); noted(42, "   ", at = date.plusSeconds(120))
        noted(43, "Outro exercício", at = date.plusSeconds(180))
        noted(42, "Rascunho", at = date.plusSeconds(240), status = SessionStatus.DRAFT)
        val recent = noted(42, "Subir carga", at = date.plusSeconds(300), workout = "Push B")
        val page = repository.getExerciseNotesPage(42, null)
        assertEquals(listOf(recent.second, old.second), page.notes.map { it.sessionExerciseId })
        assertEquals(listOf("Subir carga" to "Push B", "Ombro incomodou" to "Push A"), page.notes.map { it.note to it.workoutName })
        assertEquals(listOf(date.plusSeconds(300), date), page.notes.map { it.startedAt })
        assertNull(page.nextCursor)
        // A partir de um treino concluído: só os anteriores a ele, sem o próprio treino.
        val before = ExerciseNotesCursor(date.plusSeconds(300), recent.first, 0)
        assertEquals(listOf(old.second), repository.getExerciseNotesPage(42, before).notes.map { it.sessionExerciseId })
    }

    @Test fun exerciseNotesPageByTwentyAndBreakTiesBySessionAndOccurrence() = runBlocking {
        val ids = (1..23).map { noted(42, "Nota $it").second } // mesma data: desempate por treino e ocorrência
        val first = repository.getExerciseNotesPage(42, null)
        assertEquals(ids.reversed().take(20), first.notes.map { it.sessionExerciseId })
        val second = repository.getExerciseNotesPage(42, first.nextCursor)
        assertEquals(ids.reversed().drop(20), second.notes.map { it.sessionExerciseId })
        assertNull(second.nextCursor)
        // Duas ocorrências no mesmo treino seguem a ordem decrescente da ocorrência.
        val dao = db.sessionDao()
        val session = noted(50, "Primeira", at = date.plusSeconds(10)).first
        val again = dao.insertSessionExercise(SessionExerciseEntity(sessionId = session, exerciseId = 50, exerciseName = "Supino",
            muscleGroups = emptySet(), position = 3, targetSets = 1, repMin = 8, repMax = 12, restSeconds = 60, note = "Segunda"))
        assertEquals(listOf("Segunda", "Primeira"), repository.getExerciseNotesPage(50, null).notes.map { it.note })
        assertEquals(listOf("Primeira"), repository.getExerciseNotesPage(50, ExerciseNotesCursor(date.plusSeconds(10), session, again)).notes.map { it.note })
    }

    @Test fun paginationKeepsAllOccurrencesOfEachSessionTogetherAndUsesIdsToBreakDateTies() = runBlocking {
        val ids = (1..31).map { record(42, occurrences = 2) }
        val first = repository.getExerciseHistoryPage(42, TrackingType.WEIGHT_REPS, null)
        assertEquals(ids.reversed().take(25), first.entries.map { it.session.id })
        assertTrue(first.entries.all { it.occurrences.size == 2 })
        val second = repository.getExerciseHistoryPage(42, TrackingType.WEIGHT_REPS, first.nextCursor)
        assertEquals(ids.reversed().drop(25), second.entries.map { it.session.id }); assertNull(second.nextCursor)
        assertEquals(31, (first.entries + second.entries).map { it.session.id }.distinct().size)
    }
    @Test fun onlyOriginalIdentityAndCompatibleTypeInCompletedSessionsAreIncluded() = runBlocking {
        val weight = record(42)
        record(43); record(42, TrackingType.TIME); record(42, status = SessionStatus.DRAFT)
        val page = repository.getExerciseHistoryPage(42, TrackingType.WEIGHT_REPS, null)
        assertEquals(listOf(weight), page.entries.map { it.session.id })
        val occurrence = page.entries.single().occurrences.single()
        assertEquals(0.0, occurrence.sets[0].weightKg!!, 0.0); assertEquals(0, occurrence.sets[0].reps)
        assertNull(occurrence.sets[1].weightKg); assertNull(occurrence.sets[1].reps)
        val timed = repository.getExerciseHistoryPage(42, TrackingType.TIME, null).entries.single().occurrences.single()
        assertEquals(45, timed.sets[0].durationSeconds); assertNull(timed.sets[1].durationSeconds)
    }
    @Test fun renamedAndDeletedLibraryEntryDoesNotChangeHistoricalSnapshots() = runBlocking {
        val exercises = ExerciseRepositoryImpl(db, db.exerciseDao())
        val id = (exercises.createCustom(ExerciseDraft("Nome atual")) as SaveExerciseResult.Saved).exerciseId
        record(id)
        val before = repository.getExerciseHistoryPage(id, TrackingType.WEIGHT_REPS, null)
        exercises.updateCustom(id, ExerciseDraft("Renomeado")); exercises.deleteCustom(id)
        assertEquals(before, repository.getExerciseHistoryPage(id, TrackingType.WEIGHT_REPS, null))
        assertEquals("Mesmo nome", before.entries.single().occurrences.single().name)
        assertEquals(37L, before.entries.single().occurrences.single().target.rest.seconds)
    }
    @Test fun statsCountOnlyCompletedSessionsWithCompletedSetsOfTheSameIdentityAndType() = runBlocking {
        assertEquals(ExerciseHistoryStats(0, null), repository.getExerciseHistoryStats(42, TrackingType.WEIGHT_REPS))
        record(42, occurrences = 2) // duas ocorrências na mesma sessão contam uma vez
        val latest = date.plusSeconds(3_600)
        record(42, at = latest)
        record(42, at = latest.plusSeconds(60), status = SessionStatus.DRAFT)
        record(42, TrackingType.TIME, at = latest.plusSeconds(120))
        record(43, at = latest.plusSeconds(180))
        // Sessão finalizada parcialmente, sem série concluída do exercício: não conta.
        val dao = db.sessionDao()
        val partial = dao.insertSession(SessionEntity(status = SessionStatus.COMPLETED, sourcePlanId = null, planName = "P",
            sourceWorkoutId = null, workoutName = "A", startedAt = latest.plusSeconds(240), finishedAt = latest.plusSeconds(300)))
        val ex = dao.insertSessionExercise(SessionExerciseEntity(sessionId = partial, exerciseId = 42, exerciseName = "Mesmo nome",
            muscleGroups = emptySet(), position = 0, targetSets = 1, repMin = 8, repMax = 12, restSeconds = 60))
        dao.insertSet(SessionSetEntity(sessionExerciseId = ex, position = 0, weightKg = 20.0, reps = 10, isCompleted = false))
        assertEquals(ExerciseHistoryStats(2, latest), repository.getExerciseHistoryStats(42, TrackingType.WEIGHT_REPS))
        assertEquals(ExerciseHistoryStats(1, latest.plusSeconds(120)), repository.getExerciseHistoryStats(42, TrackingType.TIME))
    }
    @Test fun statsSurviveDeletionOfTheLibraryExercise() = runBlocking {
        val exercises = ExerciseRepositoryImpl(db, db.exerciseDao())
        val id = (exercises.createCustom(ExerciseDraft("Temporário")) as SaveExerciseResult.Saved).exerciseId
        record(id)
        exercises.deleteCustom(id)
        assertEquals(ExerciseHistoryStats(1, date), repository.getExerciseHistoryStats(id, TrackingType.WEIGHT_REPS))
    }
    @Test fun orderingUsesDateBeforeIdAndMissingIdentityNeverFallsBackToNames() = runBlocking {
        val newer = record(42, at = date.plusSeconds(1)); record(42)
        assertEquals(newer, repository.getExerciseHistoryPage(42, TrackingType.WEIGHT_REPS, null).entries.first().session.id)
        assertTrue(repository.getExerciseHistoryPage(44, TrackingType.WEIGHT_REPS, null).entries.isEmpty())
    }
}
