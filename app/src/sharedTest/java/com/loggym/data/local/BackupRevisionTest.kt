package com.loggym.data.local

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.FakeUserPreferences
import com.loggym.data.backup.BackupColumns
import com.loggym.data.repository.*
import com.loggym.domain.logic.SetValues
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.time.*

/** S19: cada origem de alteração precisa contar exatamente no grupo certo, e nenhuma operação sem efeito pode contar. */
@RunWith(AndroidJUnit4::class)
class BackupRevisionTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val name = "backup-revision-test.db"
    private val clock = Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC)
    private lateinit var db: LogGymDatabase
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var exercises: ExerciseRepositoryImpl

    @Before fun setup() { context.deleteDatabase(name); open() }
    @After fun close() { db.close(); context.deleteDatabase(name) }

    private fun open() {
        db = Room.databaseBuilder(context, LogGymDatabase::class.java, name)
            .addCallback(BackupRevisionCallback()).addCallback(FullLibrary.Callback()).addCallback(NativeExerciseSeedCallback()).build()
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock)
        sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, FakeUserPreferences())
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao())
    }

    private enum class Counts { CATALOG, CATALOG_AND_HISTORY, HISTORY, HISTORY_AND_FINISHED, NOTHING }

    private suspend fun <T> expect(counts: Counts, label: String, action: suspend () -> T): T {
        val before = db.backupRevisionDao().get()!!
        val result = action()
        val after = db.backupRevisionDao().get()!!
        assertEquals("cadastro: $label", counts in setOf(Counts.CATALOG, Counts.CATALOG_AND_HISTORY), after.catalog > before.catalog)
        assertEquals("histórico: $label", counts in setOf(Counts.HISTORY, Counts.HISTORY_AND_FINISHED, Counts.CATALOG_AND_HISTORY), after.history > before.history)
        assertEquals("finalização: $label", if (counts == Counts.HISTORY_AND_FINISHED) 1L else 0L, after.finished - before.finished)
        return result
    }

    @Test fun everyOriginCountsOnceInItsOwnGroupAndNoOpsDoNotCount() = runBlocking {
        val exercise = (expect(Counts.CATALOG, "criar exercício") { exercises.createCustom(ExerciseDraft("Remada teste")) } as SaveExerciseResult.Saved).exerciseId
        expect(Counts.NOTHING, "nome repetido é recusado") { exercises.createCustom(ExerciseDraft("Remada teste")) }
        expect(Counts.CATALOG, "observação") { exercises.updateUserNote(exercise, "Banco 3") }
        expect(Counts.NOTHING, "mesma observação") { exercises.updateUserNote(exercise, "Banco 3") }
        expect(Counts.CATALOG, "pré-preenchimento por exercício") { exercises.updatePrefillOverride(exercise, true) }
        val groups = MuscleGroupRepositoryImpl(db, com.loggym.nativeGroupNames, com.loggym.domain.backup.PersistenceCoordinator())
        val group = (expect(Counts.CATALOG, "criar grupo") { groups.create("Serrátil") } as SaveMuscleGroupResult.Saved).id
        expect(Counts.NOTHING, "grupo repetido é recusado") { groups.create("serratil") }
        expect(Counts.CATALOG, "renomear grupo") { groups.update(group, "Core") }
        expect(Counts.NOTHING, "mesmo nome de grupo") { groups.update(group, "Core") }
        expect(Counts.CATALOG, "tornar subgrupo") { groups.update(group, "Core", MuscleGroup.ABS) }
        expect(Counts.CATALOG, "voltar a grupo principal") { groups.update(group, "Core") }
        expect(Counts.CATALOG, "arquivar grupo") { groups.setArchived(group, true) }
        expect(Counts.NOTHING, "arquivar de novo") { groups.setArchived(group, true) }
        expect(Counts.CATALOG, "reativar grupo") { groups.setArchived(group, false) }
        val draftOf = { factor: Int -> ExerciseDraft("Remada teste", MuscleParticipations(mapOf(group to factor), group)) }
        expect(Counts.CATALOG, "associar grupo") { exercises.update(exercise, draftOf(100)) }
        expect(Counts.CATALOG, "alterar só o fator") { exercises.update(exercise, draftOf(40)) }
        expect(Counts.NOTHING, "salvar sem mudar") { exercises.update(exercise, draftOf(40)) }
        val seen = expect(Counts.NOTHING, "ver os impactos da exclusão") { groups.previewDeletion(group) }!!
        exercises.updateUserNote(exercise, "Banco 4"); exercises.update(exercise, draftOf(60))
        expect(Counts.NOTHING, "exclusão com impactos antigos é recusada") { groups.delete(seen.copy(exercises = emptyList())) }
        expect(Counts.CATALOG, "excluir grupo em uso") { groups.delete(groups.previewDeletion(group)!!) }
        val native = exercises.observeAll().first().first { !it.isCustom }
        expect(Counts.CATALOG, "editar nativo") { exercises.update(native.id, ExerciseDraft("Nativo meu", native.muscles, native.description, native.trackingType,
            native.isUnilateral, native.equipment, native.isAlternating)) }
        expect(Counts.CATALOG, "restaurar nativo") { exercises.restoreNative(native.id) }
        expect(Counts.NOTHING, "restaurar de novo") { exercises.restoreNative(native.id) }
        val plan = expect(Counts.CATALOG, "criar plano") { plans.createPlan("Plano") }
        expect(Counts.CATALOG_AND_HISTORY, "ativar plano") { plans.setActivePlan(plan) }
        // UX-FB-40: mudar o volume do plano ativo grava também a versão dele, que é histórico.
        val workout = expect(Counts.CATALOG, "criar divisão") { plans.addWorkout(plan, "A") }
        val second = plans.addWorkout(plan, "B")
        expect(Counts.CATALOG, "reordenar divisões") { plans.reorderWorkouts(listOf(second, workout)) }
        val item = expect(Counts.CATALOG_AND_HISTORY, "prescrever") { plans.addExerciseToWorkout(workout, exercise, ExerciseTarget.Repetitions(2, 8, 12, Duration.ofSeconds(60))) }
        expect(Counts.CATALOG_AND_HISTORY, "alterar meta") { plans.updateWorkoutExercise(item, ExerciseTarget.Repetitions(3, 8, 12, Duration.ofSeconds(60))) }

        expect(Counts.HISTORY, "iniciar treino") { sessions.startSession(workout) }
        var draft = sessions.observeDraft().first()!!
        val set = draft.exercises.single().sets.first().id
        expect(Counts.HISTORY, "preencher série") { sessions.updateSetValues(set, SetValues(20.0, 10)) }
        expect(Counts.HISTORY, "concluir série") { sessions.saveSetAndSetCompleted(set, SetValues(20.0, 10), true) }
        expect(Counts.HISTORY, "pular descanso") { sessions.skipRest(draft.id) }
        expect(Counts.NOTHING, "pular descanso sem descanso") { sessions.skipRest(draft.id) }
        expect(Counts.HISTORY, "anotar") { sessions.setExerciseNote(draft.exercises.single().id, "Subir a carga") }
        expect(Counts.HISTORY_AND_FINISHED, "finalizar") { sessions.finishSession(draft.id) }
        val done = sessions.observeHistory().first().single().id
        expect(Counts.HISTORY, "marcar como parcial") { sessions.setSessionPartial(done, true) }
        expect(Counts.HISTORY, "excluir treino") { sessions.deleteCompletedSession(done) }
        expect(Counts.HISTORY, "desfazer exclusão não é nova finalização") { sessions.undoDeleteCompletedSession() }

        sessions.startSession(workout)
        draft = sessions.observeDraft().first()!!
        expect(Counts.HISTORY, "descartar") { sessions.discardSession(draft.id) }
        expect(Counts.CATALOG_AND_HISTORY, "excluir plano em cascata") { plans.deletePlan(plan) }
    }

    @Test fun rolledBackTransactionDoesNotCountAndReopeningTheAppKeepsTheRevision() = runBlocking {
        val exercise = (exercises.createCustom(ExerciseDraft("Remada teste")) as SaveExerciseResult.Saved).exerciseId
        val before = db.backupRevisionDao().get()!!
        runCatching { db.withTransaction { db.exerciseDao().updateUserNote(exercise, "Perdida"); error("falha depois da escrita") } }
        assertEquals(before, db.backupRevisionDao().get())
        db.close(); open()
        // A sincronização do catálogo roda a cada abertura e não pode parecer uma alteração do usuário.
        assertEquals(before, db.backupRevisionDao().get())
    }

    @Test fun everyExportedColumnIsWatchedAndOutdatedTriggersAreReplacedOnOpen() = runBlocking {
        val sql = db.openHelper.writableDatabase
        BackupColumns.all.forEach { (table, columns) ->
            val body = trigger("backup_revision_${table}_update")
            columns.forEach { assertTrue("$table.${it.name}", body.contains("OLD.`${it.name}` IS NOT NEW.`${it.name}`")) }
        }
        val expected = trigger("backup_revision_plans_update")
        sql.execSQL("DROP TRIGGER backup_revision_plans_update")
        sql.execSQL("CREATE TRIGGER backup_revision_plans_update AFTER UPDATE ON plans WHEN OLD.name IS NOT NEW.name BEGIN UPDATE backup_revision SET catalog = catalog + 1 WHERE id = 1; END")
        sql.execSQL("DROP TRIGGER backup_revision_plans_insert")
        db.close(); open()
        assertEquals(expected, trigger("backup_revision_plans_update"))
        expect(Counts.CATALOG, "gatilho reposto") { plans.createPlan("Novo") }
        Unit
    }

    private fun trigger(name: String) = db.openHelper.writableDatabase
        .query("SELECT sql FROM sqlite_master WHERE type='trigger' AND name=?", arrayOf(name)).use { check(it.moveToFirst()) { name }; it.getString(0) }
}
