package com.loggym.data.repository

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.FakeUserPreferences
import com.loggym.data.local.*
import com.loggym.domain.backup.PersistenceCoordinator
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import com.loggym.nativeGroupNames
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.*

/** UX-FB-22/23: ciclo de vida dos grupos e o efeito da classificação atual sobre os treinos. */
@RunWith(AndroidJUnit4::class)
class MuscleGroupRepositoryTest {
    private lateinit var db: LogGymDatabase
    private lateinit var groups: MuscleGroupRepositoryImpl
    private lateinit var exercises: ExerciseRepositoryImpl
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var sessions: SessionRepositoryImpl
    private val clock = Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC)

    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), LogGymDatabase::class.java)
            .addCallback(BackupRevisionCallback()).addCallback(FullLibrary.Callback()).addCallback(NativeExerciseSeedCallback()).build()
        val coordinator = PersistenceCoordinator()
        groups = MuscleGroupRepositoryImpl(db, nativeGroupNames, coordinator)
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao(), coordinator)
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock, coordinator)
        sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, FakeUserPreferences(), coordinator)
    }
    @After fun close() = db.close()

    private suspend fun group(name: String) = (groups.create(name) as SaveMuscleGroupResult.Saved).id
    private suspend fun exercise(name: String, muscles: MuscleParticipations) =
        (exercises.createCustom(ExerciseDraft(name, muscles)) as SaveExerciseResult.Saved).exerciseId
    private suspend fun delete(id: CustomMuscleGroupId) = groups.previewDeletion(id)?.let { groups.delete(it) } ?: DeleteMuscleGroupResult.NOT_FOUND
    private suspend fun stored() = groups.observeCustom().first()

    /** Treino concluído com [sets] séries de 50 kg × 10 no exercício. */
    private suspend fun train(exerciseId: Long, sets: Int = 3): Long {
        val plan = plans.createPlan("Plano"); plans.setActivePlan(plan)
        val workout = plans.addWorkout(plan, "A")
        plans.addExerciseToWorkout(workout, exerciseId, ExerciseTarget.Repetitions(sets, 8, 12, Duration.ZERO))
        sessions.startSession(workout)
        val draft = sessions.observeDraft().first()!!
        draft.exercises.single().sets.forEach { sessions.saveSetAndSetCompleted(it.id, SetValues(50.0, 10), true) }
        sessions.finishSession(draft.id)
        return draft.id
    }

    @Test fun namesAreCleanedLimitedAndUniqueAgainstNativesAndArchived() = runBlocking {
        val id = group("  Lombar   baixa ")
        assertEquals(listOf(CustomMuscleGroup(id, "Lombar baixa")), stored())
        assertEquals(SaveMuscleGroupResult.BlankName, groups.create("  "))
        assertEquals(SaveMuscleGroupResult.NameTooLong, groups.create("x".repeat(61)))
        group("x".repeat(60))
        for (name in listOf("lombar BAIXA", "Lômbar baixa", "costas", "TRICEPS")) assertEquals(name, SaveMuscleGroupResult.DuplicateName, groups.create(name))
        groups.setArchived(id, true)
        assertEquals(SaveMuscleGroupResult.DuplicateName, groups.create("Lombar baixa"))
        // Renomear para uma variação do próprio nome é permitido e mantém a identidade.
        assertEquals(SaveMuscleGroupResult.Saved(id), groups.update(id, "LOMBAR BAIXA"))
        assertEquals(SaveMuscleGroupResult.DuplicateName, groups.update(id, "Peito"))
        assertEquals(CustomMuscleGroup(id, "LOMBAR BAIXA", isArchived = true), stored().first())
        assertEquals(SaveMuscleGroupResult.NotFound, groups.update(CustomMuscleGroupId.new(), "Outro"))
    }

    @Test fun archivedGroupStaysWhereItIsUsedAndRefusesNewAssociations() = runBlocking {
        val id = group("Core")
        val used = exercise("Extensão", MuscleParticipations.of(id))
        groups.setArchived(id, true)
        assertEquals(SaveExerciseResult.InvalidGroup, exercises.createCustom(ExerciseDraft("Novo", MuscleParticipations.of(id))))
        val other = exercise("Outro", MuscleParticipations.of(MuscleGroup.BACK))
        assertEquals(SaveExerciseResult.InvalidGroup, exercises.update(other, ExerciseDraft("Outro", MuscleParticipations.of(MuscleGroup.BACK, id))))
        // Quem já usava pode ser editado sem perder o grupo.
        assertEquals(SaveExerciseResult.Saved(used), exercises.update(used, ExerciseDraft("Extensão lombar", MuscleParticipations(mapOf(id to 70), id))))
        assertEquals(70, db.exerciseDao().getById(used)!!.muscles.contribution(id))
        groups.setArchived(id, false)
        assertEquals(SaveExerciseResult.Saved(other), exercises.update(other, ExerciseDraft("Outro", MuscleParticipations.of(MuscleGroup.BACK, id))))
        assertEquals(SaveExerciseResult.InvalidGroup, exercises.createCustom(ExerciseDraft("Inexistente", MuscleParticipations.of(CustomMuscleGroupId.new()))))
    }

    /** Excluir reclassifica em todo lugar que cita o grupo e não mexe em mais nada. */
    @Test fun deletingASubgroupMovesItsShareToTheParentEverywhere() = runBlocking {
        val teres = (groups.create("Redondo", MuscleGroup.BACK) as SaveMuscleGroupResult.Saved).id
        val muscles = MuscleParticipations(mapOf(teres to 90, MuscleGroup.LATS to 40, MuscleGroup.BICEPS to 50), teres)
        val expected = MuscleParticipations(mapOf(MuscleGroup.BACK to 90, MuscleGroup.LATS to 40, MuscleGroup.BICEPS to 50), MuscleGroup.BACK)
        val pull = exercise("Puxada minha", muscles); val gone = exercise("Antigo", muscles); val loose = exercise("Avulso", MuscleParticipations.of(teres))
        exercises.updateUserNote(pull, "Banco 3")
        val old = train(gone); exercises.deleteCustom(gone)
        val done = train(pull)
        val plan = db.planDao().getActivePlan()!!.id
        sessions.startSession(plans.observePlan(plan).first()!!.workouts.single().id)
        val draft = sessions.observeDraft().first()!!
        val before = db.exerciseDao().getById(pull)!!; val planBefore = plans.observePlan(plan).first()!!
        val totals = sessions.observeHistoryExercises().first(); val summaries = sessions.observeHistory().first()
        val hierarchy = MuscleHierarchy(stored())
        fun counted(rows: List<com.loggym.domain.logic.HistoryExerciseTotals>, by: MuscleHierarchy) =
            rows.map { row -> MuscleGroup.entries.map { by.contribution(row.muscles, it) } to (row.completedSets to row.volumeKg) }

        val preview = groups.previewDeletion(teres)!!
        assertEquals(listOf(
            AffectedExercise(gone, "Antigo", isDeleted = true, emptyList(), 1, inDraft = false, expected),
            AffectedExercise(loose, "Avulso", isDeleted = false, emptyList(), 0, inDraft = false, MuscleParticipations.of(MuscleGroup.BACK)),
            AffectedExercise(pull, "Puxada minha", isDeleted = false, listOf("Plano"), 1, inDraft = true, expected)), preview.exercises)
        assertEquals(DeleteMuscleGroupResult.DELETED, groups.delete(preview))

        assertTrue(stored().isEmpty()); assertFalse(db.muscleGroupDao().isReferenced(teres.key))
        assertEquals(before.copy(muscleGroups = expected.factors, primaryGroup = expected.primary), db.exerciseDao().getById(pull))
        assertEquals(planBefore.workouts.single().exercises.map { it.target }, plans.observePlan(plan).first()!!.workouts.single().exercises.map { it.target })
        val after = sessions.observeHistoryExercises().first()
        assertEquals(counted(totals, hierarchy), counted(after, MuscleHierarchy.NATIVE))
        assertEquals(summaries, sessions.observeHistory().first())
        assertEquals(draft.exercises.map { it.copy(muscles = expected) }, sessions.observeDraft().first()!!.exercises)
        listOf(old, done, draft.id).forEach { assertEquals(listOf(expected), sessions.getPlannedExercises(it).map { planned -> planned.muscles }) }
    }

    @Test fun deletingAGroupLeavesExercisesWithoutItAndKeepsTheRest() = runBlocking {
        val core = group("Core"); val deep = (groups.create("Profundos", core) as SaveMuscleGroupResult.Saved).id
        val only = exercise("Vácuo", MuscleParticipations.of(deep))
        val native = exercises.observeAll().first().first { !it.isCustom && it.mainGroup == MuscleGroup.QUADS }
        val mixed = MuscleParticipations(mapOf(core to 100, MuscleGroup.QUADS to 60), core)
        exercises.update(native.id, ExerciseDraft(native.name, mixed, native.description, native.trackingType, native.isUnilateral, native.equipment, native.isAlternating))
        val session = train(only)
        val volume = sessions.observeHistory().first().single().volumeKg
        assertEquals(setOf(only, native.id), groups.previewDeletion(core)!!.exercises.map { it.exerciseId }.toSet())
        assertEquals(DeleteMuscleGroupResult.DELETED, delete(core))
        assertEquals(MuscleParticipations.NONE, db.exerciseDao().getById(only)!!.muscles)
        assertEquals(1_500.0, volume!!, 0.0); assertEquals(volume, sessions.observeHistory().first().single().volumeKg)
        assertEquals(MuscleParticipations.NONE, sessions.observeSession(session).first()!!.exercises.single().muscles)
        val edited = db.exerciseDao().getById(native.id)!!
        assertEquals(MuscleParticipations(mapOf(MuscleGroup.QUADS to 60), MuscleGroup.QUADS), edited.muscles)
        // Continua uma edição da pessoa: abrir o app não devolve a classificação do catálogo.
        assertTrue(NativeField.MUSCLES in edited.overrides)
        NativeCatalogSync.sync(db.openHelper.writableDatabase)
        assertEquals(edited, db.exerciseDao().getById(native.id))
    }

    /** O treino guarda a classificação do dia: sem impacto a mostrar, mas a referência antiga também sai. */
    @Test fun referencesLeftOnlyInPastSnapshotsAreCleanedToo() = runBlocking {
        val id = group("Core"); val used = exercise("Extensão", MuscleParticipations.of(id)); train(used)
        exercises.update(used, ExerciseDraft("Extensão", MuscleParticipations.of(MuscleGroup.ABS)))
        assertTrue(db.muscleGroupDao().isReferenced(id.key))
        assertTrue(groups.previewDeletion(id)!!.exercises.isEmpty())
        assertEquals(DeleteMuscleGroupResult.DELETED, delete(id)); assertEquals(DeleteMuscleGroupResult.NOT_FOUND, delete(id))
        assertFalse(db.muscleGroupDao().isReferenced(id.key))
        assertEquals(MuscleParticipations.of(MuscleGroup.ABS), sessions.observeHistoryExercises().first().single().muscles)
    }

    @Test fun undoingASessionNeverBringsBackADeletedGroup() = runBlocking {
        val id = group("Core"); val used = exercise("Extensão", MuscleParticipations.of(id)); val session = train(used)
        sessions.deleteCompletedSession(session)
        assertEquals(DeleteMuscleGroupResult.DELETED, delete(id))
        assertFalse(sessions.undoDeleteCompletedSession())
        assertTrue(sessions.observeHistory().first().isEmpty())
    }

    /** Uma falha no meio desfaz tudo: nem o exercício já reclassificado fica alterado. */
    @Test fun failureWhileReclassifyingChangesNothing() = runBlocking {
        val id = group("Core"); val used = exercise("Extensão", MuscleParticipations.of(id)); train(used)
        // Texto fora da forma de gravação: a reclassificação não o alcança.
        db.openHelper.writableDatabase.execSQL("UPDATE session_exercises SET muscle_groups = '${id.key}=100,back=50'")
        val before = db.exerciseDao().getById(used)
        try { delete(id); fail("Deveria falhar") } catch (error: IllegalStateException) { assertTrue(error.message!!.startsWith("Grupo ainda citado")) }
        assertEquals(before, db.exerciseDao().getById(used)); assertEquals(listOf(id), stored().map { it.id })
    }

    /** UX-FB-34: dois níveis, com principal nativo ou personalizado existente e ativo. */
    @Test fun subgroupsHaveOnlyTwoLevelsAndProtectTheirParent() = runBlocking {
        val core = group("Core"); val other = group("Outro")
        val deep = (groups.create("Profundos", core) as SaveMuscleGroupResult.Saved).id
        assertEquals(SaveMuscleGroupResult.Saved(deep), groups.update(deep, "Profundos", MuscleGroup.ABS))
        assertEquals(SaveMuscleGroupResult.Saved(deep), groups.update(deep, "Profundos", core))
        assertEquals(core, stored().single { it.id == deep }.parent)
        val invalid = SaveMuscleGroupResult.InvalidParent
        assertEquals("subgrupo de subgrupo", invalid, groups.create("X", deep))
        assertEquals("subgrupo nativo", invalid, groups.create("X", MuscleGroup.LATS))
        assertEquals("inexistente", invalid, groups.create("X", CustomMuscleGroupId.new()))
        assertEquals("de si mesmo", invalid, groups.update(other, "Outro", other))
        assertEquals("tem subgrupos", invalid, groups.update(core, "Core", other))
        groups.setArchived(other, true)
        assertEquals("arquivado", invalid, groups.create("X", other))
        // Arquivar o principal tira os subgrupos das novas escolhas, mas não de quem já usa.
        val used = exercise("Vácuo", MuscleParticipations.of(deep))
        groups.setArchived(core, true)
        assertEquals(SaveExerciseResult.InvalidGroup, exercises.createCustom(ExerciseDraft("Nova", MuscleParticipations.of(deep))))
        assertEquals(SaveExerciseResult.Saved(used), exercises.update(used, ExerciseDraft("Vácuo em pé", MuscleParticipations.of(deep))))
        assertEquals(SaveMuscleGroupResult.Saved(deep), groups.update(deep, "Abdômen profundo", core))
        exercises.deleteCustom(used)
        assertEquals(DeleteMuscleGroupResult.DELETED, delete(deep)); assertEquals(DeleteMuscleGroupResult.DELETED, delete(core))
    }

    /** Só exclui o que a pessoa viu: cada mudança depois do aviso impede a exclusão e não altera nada. */
    @Test fun deletionIsRefusedWhenAnyImpactChangedAfterThePreview() = runBlocking {
        val core = group("Core"); val other = group("Outro")
        val deep = (groups.create("Profundos", core) as SaveMuscleGroupResult.Saved).id; val foreign = (groups.create("De fora", other) as SaveMuscleGroupResult.Saved).id
        val used = exercise("Giro próprio", MuscleParticipations.of(deep)); val plan = plans.createPlan("Plano"); val workout = plans.addWorkout(plan, "A")
        plans.setActivePlan(plan)
        val changes: List<Pair<String, suspend () -> Unit>> = listOf(
            "novo subgrupo" to { groups.create("Oblíquos da casa", core) },
            "novo exercício" to { exercise("Outro giro", MuscleParticipations.of(core)) },
            "outro fator" to { exercises.update(used, ExerciseDraft("Giro próprio", MuscleParticipations(mapOf(deep to 70, MuscleGroup.ABS to 20), deep))) },
            "entrou em um plano" to { plans.addExerciseToWorkout(workout, used, ExerciseTarget.Repetitions(1, 8, 12, Duration.ZERO)) },
            "treino iniciado" to { sessions.startSession(workout) })
        for ((reason, change) in changes) {
            val seen = groups.previewDeletion(core)!!
            change()
            val before = stored() to db.exerciseDao().getAll()
            assertEquals(reason, DeleteMuscleGroupResult.CHANGED, groups.delete(seen))
            assertEquals(reason, before, stored() to db.exerciseDao().getAll())
        }
        assertEquals(DeleteMuscleGroupResult.DELETED, delete(core))
        assertEquals(listOf(other, foreign), stored().map { it.id })
    }

    /** Um "Lombar" da pessoa, anterior ao subgrupo nativo, continua editável; um novo com esse nome é recusado. */
    @Test fun nameTakenByANewNativeSubgroupStaysWithItsOwner() = runBlocking {
        assertEquals(SaveMuscleGroupResult.DuplicateName, groups.create("Lombar"))
        val id = CustomMuscleGroupId.new()
        db.muscleGroupDao().insert(com.loggym.data.local.entity.CustomMuscleGroupEntity(key = id.key, name = "Lombar"))
        assertEquals(SaveMuscleGroupResult.Saved(id), groups.update(id, "Lombar", MuscleGroup.BACK))
        assertEquals(CustomMuscleGroup(id, "Lombar", parent = MuscleGroup.BACK), stored().single())
        assertEquals(SaveMuscleGroupResult.DuplicateName, groups.update(id, "Dorsais", MuscleGroup.BACK))
    }

    @Test fun deletingAndAssociatingAtTheSameTimeNeverLeavesAnUnknownGroup() = runBlocking {
        repeat(10) { round ->
            val id = group("Grupo $round")
            val (saved, deleted) = withContext(Dispatchers.IO) {
                val save = async { exercises.createCustom(ExerciseDraft("Exercício $round", MuscleParticipations.of(id))) }
                val delete = async { delete(id) }
                save.await() to delete.await()
            }
            if (deleted == DeleteMuscleGroupResult.CHANGED) assertTrue(saved is SaveExerciseResult.Saved)
            else { assertEquals(DeleteMuscleGroupResult.DELETED, deleted); assertFalse(db.muscleGroupDao().isReferenced(id.key)) }
        }
    }

    /** Fator, grupo e principal atuais valem para treinos já feitos, sem regravar nada neles; excluir congela o último estado. */
    @Test fun currentClassificationAppliesToPastSessionsAndIsFrozenOnDelete() = runBlocking {
        val lombar = group("Core")
        val id = exercise("Remada", MuscleParticipations.of(MuscleGroup.BACK, MuscleGroup.BICEPS))
        val session = train(id)
        val raw = sessions.observeSession(session).first()!!
        suspend fun row() = sessions.observeHistoryExercises().first().single { it.sessionId == session }
        assertEquals(MuscleParticipations.of(MuscleGroup.BACK, MuscleGroup.BICEPS), raw.exercises.single().muscles)

        val edited = MuscleParticipations(mapOf(MuscleGroup.BACK to 80, lombar to 25), lombar)
        exercises.update(id, ExerciseDraft("Remada nova", edited))
        assertEquals(edited, row().muscles)
        assertEquals(3 to 1_500.0, row().completedSets to row().volumeKg)
        assertEquals(raw, sessions.observeSession(session).first())

        exercises.deleteCustom(id)
        assertEquals(edited, row().muscles)
        assertEquals("Remada", row().exerciseName); assertEquals(id, row().exerciseId)
        assertEquals(raw.exercises.single().sets, sessions.observeSession(session).first()!!.exercises.single().sets)
    }

    /** O snapshot acompanha todos os caminhos que colocam um exercício em um treino. */
    @Test fun everyPathRecordsPrimaryAndFactors() = runBlocking {
        val first = MuscleParticipations(mapOf(MuscleGroup.BACK to 40, MuscleGroup.BICEPS to 90), MuscleGroup.BICEPS)
        val second = MuscleParticipations(mapOf(MuscleGroup.CHEST to 10), MuscleGroup.CHEST)
        val a = exercise("A", first); val b = exercise("B", second)
        val done = train(a, sets = 1)
        assertEquals(listOf(first), sessions.observeSession(done).first()!!.exercises.map { it.muscles })
        sessions.addCompletedExercise(done, b)
        assertEquals(listOf(first, second), sessions.observeSession(done).first()!!.exercises.map { it.muscles })
        sessions.replaceCompletedExercise(sessions.observeSession(done).first()!!.exercises[0].id, b)
        assertEquals(listOf(second, second), sessions.observeSession(done).first()!!.exercises.map { it.muscles })
        sessions.startSession(db.planDao().getActivePlan()!!.let { plan -> plans.observePlan(plan.id).first()!!.workouts.single().id })
        val draft = sessions.observeDraft().first()!!
        sessions.addExerciseToSession(draft.id, b, InputRules.DEFAULT_TARGET)
        sessions.replaceSessionExercise(draft.id, draft.exercises.single().id, b, InputRules.DEFAULT_TARGET)
        assertEquals(listOf(second, second), sessions.observeDraft().first()!!.exercises.map { it.muscles })
    }

    /** UX-FB-21: mudar um nativo no meio do treino preserva o que foi feito; só o cronômetro que dependia do lado termina. */
    @Test fun editingANativeDuringTheSessionKeepsValuesAndStopsOnlyItsTimer() = runBlocking {
        val stopped = mutableListOf<Long?>()
        val controller = object : com.loggym.domain.rest.RestTimerController by com.loggym.domain.rest.NoOpRestTimerController {
            override fun onRestCleared(sessionId: Long?) { stopped += sessionId }
        }
        val editor = ExerciseRepositoryImpl(db, db.exerciseDao(), restTimerController = controller)
        val natives = exercises.observeAll().first()
        val side = natives.first { !it.isCustom && it.isUnilateral && it.trackingType == TrackingType.TIME }
        val row = natives.first { !it.isCustom && it.isUnilateral && it.trackingType == TrackingType.WEIGHT_REPS }
        val plan = plans.createPlan("Plano"); plans.setActivePlan(plan)
        val workout = plans.addWorkout(plan, "A")
        plans.addExerciseToWorkout(workout, row.id, ExerciseTarget.Repetitions(2, 8, 12, Duration.ZERO))
        plans.addExerciseToWorkout(workout, side.id, ExerciseTarget.Timed(1, 30, Duration.ZERO))
        sessions.startSession(workout)
        suspend fun draft() = sessions.observeDraft().first()!!
        sessions.confirmSide(draft().exercises[0].sets[0].id, SetSide.LEFT, com.loggym.domain.logic.SideValues(15.0, 10))
        sessions.startSetTimer(draft().exercises[1].sets[0].id)
        val before = draft(); assertNotNull(before.setTimer)
        fun ExerciseDraft.bilateral() = copy(isUnilateral = false)
        fun draftOf(e: Exercise) = ExerciseDraft(e.name, e.muscles, e.description, e.trackingType, e.isUnilateral, e.equipment, e.isAlternating)

        editor.update(row.id, draftOf(row).copy(description = "Outra", name = "Meu nome")); editor.update(row.id, draftOf(row).bilateral())
        assertEquals(before.setTimer, draft().setTimer); assertTrue(stopped.isEmpty())
        assertEquals(before.exercises[0].sets, draft().exercises[0].sets)
        assertFalse(draft().exercises[0].isUnilateral); assertEquals(before.exercises[0].name, draft().exercises[0].name)

        editor.update(side.id, draftOf(side).bilateral())
        assertNull(draft().setTimer); assertEquals(listOf<Long?>(before.id), stopped)
        assertEquals(before.exercises[1].sets, draft().exercises[1].sets)
        assertEquals(before.exercises.map { it.target }, draft().exercises.map { it.target })
    }
}
