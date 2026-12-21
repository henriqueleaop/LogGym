package com.loggym.data.backup

import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.data.local.*
import com.loggym.domain.backup.BackupMode
import com.loggym.FAILED_REQUIREMENT
import com.loggym.assertRejects
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.LegacyWorkoutColors
import com.loggym.domain.model.WorkoutColors
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.*
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BackupValidationTest {
    private lateinit var database: LogGymDatabase
    private val db get() = database.openHelper.writableDatabase
    @Before fun setup() {
        database = Room.inMemoryDatabaseBuilder(ApplicationProvider.getApplicationContext<Context>(), LogGymDatabase::class.java)
            .addCallback(NativeExerciseSeedCallback()).build()
    }
    @After fun close() { database.close() }
    private fun header() = BackupHeader(mode = BackupMode.FULL, createdAt = 1000, catalog = BackupFormat.catalog,
        floors = BackupData.floors(db), preferences = BackupPreferences("system", true, restSoundEnabled = true))
    @Test fun nativeCatalogAndEmptyPlansAreValid() = runBlocking {
        database.withTransaction { assertEquals(0L, BackupData.validate(db, header(), "test").plans) }
    }
    @Test fun rejectsUnknownOrAlteredNativeCatalog(): Unit = runBlocking {
        database.withTransaction {
            db.execSQL("UPDATE exercises SET name='Adulterado' WHERE id=1")
            assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { BackupData.validate(db, header(), "test") }
            db.execSQL("DROP TABLE validation_names")
            db.execSQL("UPDATE exercises SET native_key='desconhecido' WHERE id=1")
            assertRejects<IllegalArgumentException>("Catálogo nativo incompatível") { BackupData.validate(db, header(), "test") }
        }
    }
    @Test fun rejectsMultipleActivePlansAndInsufficientAllocator(): Unit = runBlocking {
        database.withTransaction {
            db.execSQL("INSERT INTO plans(id,name,is_active,created_at) VALUES (1,'A',1,1000),(2,'B',1,1000)")
            assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { BackupData.validate(db, header(), "test") }
            db.execSQL("UPDATE plans SET is_active=0 WHERE id=2")
            val bad = header().copy(floors = header().floors + ("plans" to 0L))
            assertRejects<IllegalArgumentException>("Piso de identidade inválido") { BackupData.validate(db, bad, "test") }
        }
    }
    @Test fun rejectsDuplicatePositionsButPermitsGaps(): Unit = runBlocking {
        database.withTransaction {
            db.execSQL("INSERT INTO plans(id,name,is_active,created_at) VALUES (1,'A',1,1000)")
            db.execSQL("INSERT INTO workouts(id,plan_id,name,position) VALUES (1,1,'A',3),(2,1,'B',9)")
            assertEquals(2L, BackupData.validate(db, header(), "test").workouts)
            db.execSQL("DROP TABLE validation_names")
            db.execSQL("UPDATE workouts SET position=3 WHERE id=2")
            assertRejects<IllegalArgumentException>("Posições duplicadas") { BackupData.validate(db, header(), "test") }
        }
    }
    @Test fun rejectsMissingColumnsWrongTypesAndUntrustedTableNames(): Unit = runBlocking {
        database.withTransaction {
            val source = row("exercises", "id" to 5000, "name" to "Personalizado", "muscle_groups" to "", "description" to null,
                "user_note" to null, "is_custom" to 1, "native_key" to null, "tracking_type" to "WEIGHT_REPS")
            isolated { BackupData.insert(db, source) }
            assertRejects<IllegalArgumentException>("Campos inválidos em exercises") { BackupData.insert(db, source.copy(values = JsonObject(source.values - "name"))) }
            assertRejects<NoSuchElementException> { BackupData.insert(db, source.copy(table = "exercises; DROP TABLE plans")) }
            assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { BackupData.insert(db, source.with("id" to "5000")) }
        }
    }
    /** Cada caso parte da linha válida e muda um único campo: a rejeição só pode vir dele. */
    @Test fun rejectsValuesOutsideTheirDomain(): Unit = runBlocking {
        database.withTransaction {
            val rows = completedSession()
            isolated { rows.forEach { BackupData.insert(db, it) } }
            listOf("plans" to ("is_active" to 2), "plans" to ("name" to " "),
                "workouts" to ("color" to LegacyWorkoutColors.COUNT), "workouts" to ("color" to -1),
                "sessions" to ("workout_color" to 0x3F51B5), "workouts" to ("position" to -1),
                "sessions" to ("id" to 0), "session_exercises" to ("rest_seconds" to 601),
                "session_exercises" to ("target_sets" to 0), "session_exercises" to ("muscle_groups" to "inexistente"),
                "session_exercises" to ("tracking_type" to "DISTANCE"), "session_exercises" to ("note" to " "),
                "session_exercises" to ("note" to "x".repeat(InputRules.SESSION_NOTE_MAX_LENGTH + 1)),
                "session_sets" to ("reps" to -1), "session_sets" to ("weight_kg" to -0.5),
                "session_sets" to ("is_completed" to null)).forEach { (table, change) ->
                isolated {
                    rows.takeWhile { it.table != table }.forEach { BackupData.insert(db, it) }
                    val changed = rows.first { it.table == table }.with(change)
                    try { assertRejects<IllegalArgumentException> { BackupData.insert(db, changed) } }
                    catch (error: AssertionError) { throw AssertionError("$table: $change", error) }
                }
            }
        }
    }
    /** UX-FB-25: da v9 em diante a cor é RGB obrigatório; até a v8 era índice da paleta ou nulo (automática). */
    @Test fun colorIsRgbFromV9AndPaletteIndexBefore(): Unit = runBlocking {
        database.withTransaction {
            val plan = completedSession().first()
            fun workout(version: Int, color: Any?) = BackupRow("workouts", JsonObject(mapOf("id" to json(1), "plan_id" to json(1),
                "name" to json("Push"), "position" to json(0), "color" to json(color))), version = version)
            for (color in listOf(0, 0x3F51B5, WorkoutColors.MAX_RGB)) isolated { BackupData.insert(db, plan); BackupData.insert(db, workout(9, color)) }
            for (color in listOf(null, -1, WorkoutColors.MAX_RGB + 1)) isolated {
                BackupData.insert(db, plan)
                assertRejects<IllegalArgumentException>("Cor inválida") { BackupData.insert(db, workout(9, color)) }
            }
            for (color in listOf(null, 0, LegacyWorkoutColors.COUNT - 1)) isolated { BackupData.insert(db, plan); BackupData.insert(db, workout(8, color)) }
            isolated {
                BackupData.insert(db, plan)
                assertRejects<IllegalArgumentException>("Cor inválida") { BackupData.insert(db, workout(8, 0x3F51B5)) }
            }
        }
    }
    @Test fun rejectsInconsistentSessions(): Unit = runBlocking {
        database.withTransaction {
            completedSession().forEach { BackupData.insert(db, it) }
            isolated { assertEquals(1L, BackupData.validate(db, header(), "test").sessions) }
            isolated {
                assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) {
                    BackupData.validate(db, header().copy(mode = BackupMode.WITHOUT_HISTORY), "test")
                }
            }
            listOf("UPDATE sessions SET status='OUTRO'", "UPDATE sessions SET finished_at=NULL", "UPDATE sessions SET finished_at=started_at-1",
                "UPDATE sessions SET status='DRAFT'", "UPDATE sessions SET status='DRAFT', finished_at=NULL, is_partial=1",
                "UPDATE sessions SET status='DRAFT', finished_at=NULL, rest_started_at=1000",
                "UPDATE sessions SET status='DRAFT', finished_at=NULL, rest_started_at=1000, rest_ends_at=601001",
                "UPDATE session_sets SET is_completed=0", "DELETE FROM session_sets",
                "UPDATE session_sets SET duration_seconds=30", "UPDATE session_sets SET sides_split=0, reps_right=8",
                "UPDATE session_exercises SET rep_min=13", "UPDATE session_sets SET confirmed_side='LEFT'",
                "UPDATE sessions SET rest_set_id=1").forEach { mutation ->
                isolated {
                    db.execSQL(mutation)
                    try { assertRejects<IllegalArgumentException> { BackupData.validate(db, header(), "test") } }
                    catch (error: AssertionError) { throw AssertionError(mutation, error) }
                }
            }
        }
    }
    /** Desfaz tudo o que [block] gravou, inclusive a tabela temporária da validação. */
    private inline fun isolated(block: () -> Unit) {
        db.execSQL("SAVEPOINT caso")
        block()
        db.execSQL("ROLLBACK TO caso"); db.execSQL("RELEASE caso")
    }
    private fun json(value: Any?) = when (value) { null -> JsonNull; is Number -> JsonPrimitive(value); else -> JsonPrimitive(value as String) }
    /** Versão 2: as colunas posteriores recebem o default declarado. */
    private fun row(table: String, vararg values: Pair<String, Any?>) = BackupRow(table, JsonObject(values.associate { it.first to json(it.second) }), version = 2)
    private fun BackupRow.with(change: Pair<String, Any?>) = copy(values = JsonObject(values + (change.first to json(change.second))))
    private fun completedSession() = listOf(
        row("plans", "id" to 1, "name" to "A", "is_active" to 1, "template_key" to null, "created_at" to 1000),
        row("workouts", "id" to 1, "plan_id" to 1, "name" to "Push", "position" to 0),
        row("sessions", "id" to 1, "status" to "COMPLETED", "source_plan_id" to 1, "plan_name" to "A", "source_workout_id" to 1,
            "workout_name" to "Push", "started_at" to 1000, "finished_at" to 2000, "rest_started_at" to null, "rest_ends_at" to null),
        row("session_exercises", "id" to 1, "session_id" to 1, "exercise_id" to 1, "exercise_name" to "Supino", "muscle_groups" to "",
            "position" to 0, "target_sets" to 3, "rep_min" to 8, "rep_max" to 12, "target_duration_seconds" to null,
            "rest_seconds" to 90, "tracking_type" to "WEIGHT_REPS"),
        row("session_sets", "id" to 1, "session_exercise_id" to 1, "position" to 0, "weight_kg" to 20.0, "reps" to 10,
            "duration_seconds" to null, "is_completed" to 1),
    )
}
