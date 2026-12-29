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
            .addCallback(FullLibrary.Callback()).addCallback(NativeExerciseSeedCallback()).build()
    }
    @After fun close() { database.close() }
    /** Os rótulos reais, para a colisão de nomes com os nativos. */
    private val names = com.loggym.nativeGroupNames
    private fun header() = BackupHeader(mode = BackupMode.FULL, createdAt = 1000, catalog = BackupFormat.catalog,
        floors = BackupData.floors(db), preferences = BackupPreferences("system", true, restSoundEnabled = true))
    @Test fun nativeCatalogAndEmptyPlansAreValid() = runBlocking {
        database.withTransaction { assertEquals(0L, BackupData.validate(db, header(), "test", names).plans) }
    }
    @Test fun rejectsUnknownOrAlteredNativeCatalog(): Unit = runBlocking {
        database.withTransaction {
            db.execSQL("UPDATE exercises SET name='Adulterado' WHERE id=1")
            assertRejects<IllegalArgumentException>("Exercício nativo diferente do catálogo") { BackupData.validate(db, header(), "test", names) }
            db.execSQL("DROP TABLE validation_names")
            db.execSQL("UPDATE exercises SET native_key='desconhecido' WHERE id=1")
            assertRejects<IllegalArgumentException>("Catálogo nativo incompatível") { BackupData.validate(db, header(), "test", names) }
        }
    }
    /** UX-FB-42: parte de uma observação válida e muda um campo por vez. */
    @Test fun rejectsInvalidBaseNotes(): Unit = runBlocking {
        database.withTransaction {
            fun note(base: String, text: String) = row("exercise_base_notes", "id" to 1, "base_key" to base, "note" to text).copy(version = BackupFormat.VERSION)
            isolated { BackupData.insert(db, note("supino", "x".repeat(80))); BackupData.validate(db, header(), "test", names) }
            isolated {
                BackupData.insert(db, note("base:00000000-0000-4000-8000-000000000009", "n"))
                assertRejects<IllegalArgumentException>("Observação de exercício pai desconhecido") { BackupData.validate(db, header(), "test", names) }
            }
            for (text in listOf("", " n", "x".repeat(81))) isolated {
                assertRejects<IllegalArgumentException>("Observação de exercício pai inválida") { BackupData.insert(db, note("supino", text)) }
            }
        }
    }

    /** UX-FB-30: parte de um pai e uma variação válidos e muda um campo por vez. */
    @Test fun rejectsUnknownBaseTypeAndRepeatedVariation(): Unit = runBlocking {
        database.withTransaction {
            val key = "base:00000000-0000-4000-8000-000000000001"
            val base = row("custom_exercise_bases", "id" to 1, "key" to key, "name" to "Meu pai").copy(version = BackupFormat.VERSION)
            fun variation(id: Int, vararg changes: Pair<String, Any?>) = changes.fold(row("exercises", "id" to id, "name" to "Variação $id", "muscle_groups" to "",
                "description" to null, "user_note" to null, "is_custom" to 1, "native_key" to null, "tracking_type" to "WEIGHT_REPS", "is_unilateral" to 0,
                "equipment" to "barbell", "is_alternating" to 0, "primary_group" to null, "prefill_override" to null, "overrides" to "", "base_key" to key,
                "variation_key" to null, "variation_name" to "Pegada larga", "in_library" to 1, "traits" to "", "load_mode" to null).copy(version = BackupFormat.VERSION)) { row, change -> row.with(change) }
            fun validate() = BackupData.validate(db, header(), "test", names)
            isolated {
                BackupData.insert(db, base); BackupData.insert(db, variation(5000))
                BackupData.insert(db, variation(5001, "equipment" to "smith")); BackupData.insert(db, variation(5002, "is_unilateral" to 1))
                BackupData.insert(db, variation(5003, "variation_name" to "Outra")); BackupData.insert(db, variation(5004, "variation_name" to null))
                BackupData.insert(db, variation(5006, "traits" to "grip=semi_pronated,width=wide")); BackupData.insert(db, variation(5007, "traits" to "width=wide"))
                BackupData.insert(db, variation(5005, "base_key" to "supino", "variation_name" to null, "variation_key" to "reto", "equipment" to "kettlebell"))
                validate()
            }
            for (text in listOf("grip=torta", "width=wide,grip=pronated", "grip=pronated,grip=neutral", "grip")) isolated {
                BackupData.insert(db, base)
                assertRejects<IllegalArgumentException>("Características de variação inválidas") { BackupData.insert(db, variation(5000, "traits" to text)) }
            }
            // UX-FB-60: o jeito de anotar a carga, só os que existem.
            isolated {
                BackupData.insert(db, base)
                com.loggym.domain.model.LoadMode.entries.forEachIndexed { i, mode -> BackupData.insert(db, variation(5100 + i, "load_mode" to mode.key, "name" to "Carga $i", "variation_name" to "Carga $i")) }
                for (text in listOf("", "TOTAL", "libras")) assertRejects<IllegalArgumentException>("Jeito de anotar a carga inválido") { BackupData.insert(db, variation(5200, "load_mode" to text)) }
            }
            isolated {
                BackupData.insert(db, base); BackupData.insert(db, variation(5000, "traits" to "width=wide")); BackupData.insert(db, variation(5001, "traits" to "width=wide"))
                assertRejects<IllegalArgumentException>("Variação repetida") { validate() }
            }
            listOf(variation(5001) to "Variação repetida",
                // O tipo que trazia a pegada só existe em arquivos anteriores à v16.
                variation(5001, "base_key" to "remada", "variation_name" to null, "variation_key" to "baixa_supinada") to "Tipo de variação desconhecido",
                variation(5001, "variation_name" to "PEGADA LARGA") to "Variação repetida",
                variation(5001, "base_key" to "base:00000000-0000-4000-8000-000000000002") to "Exercício pai desconhecido",
                variation(5001, "base_key" to "") to "Exercício pai desconhecido",
                variation(5001, "base_key" to "supino", "variation_name" to null, "variation_key" to "martelo") to "Tipo de variação desconhecido",
                variation(5001, "base_key" to "supino", "variation_key" to "reto") to "Tipo de variação desconhecido",
                variation(5001, "base_key" to "supino", "variation_name" to null, "variation_key" to "reto", "traits" to "grip=pronated") to "Variação repetida").forEach { (row, reason) -> isolated {
                BackupData.insert(db, base); BackupData.insert(db, variation(5000)); BackupData.insert(db, row)
                assertRejects<IllegalArgumentException>(reason) { validate() }
            } }
            isolated {
                db.execSQL("UPDATE exercises SET base_key='remada', variation_key=NULL WHERE id=1")
                assertRejects<IllegalArgumentException>("Exercício nativo em outro pai") { validate() }
            }
            for (change in listOf("key" to "supino", "key" to "base:1")) assertRejects<IllegalArgumentException>("Identidade de exercício pai inválida") { BackupData.insert(db, base.with(change)) }
            assertRejects<IllegalArgumentException>("Nome de exercício pai inválido") { BackupData.insert(db, base.with("name" to " Meu pai")) }
            assertRejects<IllegalArgumentException>("Nome de variação inválido") { BackupData.insert(db, variation(5001, "variation_name" to "")) }
            assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { BackupData.insert(db, variation(5001, "in_library" to 2)) }
        }
    }
    @Test fun rejectsMultipleActivePlansAndInsufficientAllocator(): Unit = runBlocking {
        database.withTransaction {
            db.execSQL("INSERT INTO plans(id,name,is_active,created_at) VALUES (1,'A',1,1000),(2,'B',1,1000)")
            assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { BackupData.validate(db, header(), "test", names) }
            db.execSQL("UPDATE plans SET is_active=0 WHERE id=2")
            val bad = header().copy(floors = header().floors + ("plans" to 0L))
            assertRejects<IllegalArgumentException>("Piso de identidade inválido") { BackupData.validate(db, bad, "test", names) }
        }
    }
    @Test fun rejectsDuplicatePositionsButPermitsGaps(): Unit = runBlocking {
        database.withTransaction {
            db.execSQL("INSERT INTO plans(id,name,is_active,created_at) VALUES (1,'A',1,1000)")
            db.execSQL("INSERT INTO workouts(id,plan_id,name,position) VALUES (1,1,'A',3),(2,1,'B',9)")
            assertEquals(2L, BackupData.validate(db, header(), "test", names).workouts)
            db.execSQL("DROP TABLE validation_names")
            db.execSQL("UPDATE workouts SET position=3 WHERE id=2")
            assertRejects<IllegalArgumentException>("Posições duplicadas") { BackupData.validate(db, header(), "test", names) }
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
            isolated { assertEquals(1L, BackupData.validate(db, header(), "test", names).sessions) }
            isolated {
                assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) {
                    BackupData.validate(db, header().copy(mode = BackupMode.WITHOUT_HISTORY), "test", names)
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
                    try { assertRejects<IllegalArgumentException> { BackupData.validate(db, header(), "test", names) } }
                    catch (error: AssertionError) { throw AssertionError(mutation, error) }
                }
            }
        }
    }
    /** UX-FB-35: parte de um treino válido com planejado e muda um campo por vez. */
    @Test fun rejectsInconsistentPlannedWorkout(): Unit = runBlocking {
        database.withTransaction {
            completedSession().forEach { BackupData.insert(db, it) }
            BackupData.insert(db, row("session_planned_exercises", "id" to 7, "session_id" to 1, "exercise_id" to 1, "exercise_name" to "Supino",
                "muscle_groups" to "chest=100", "primary_group" to "chest", "position" to 0, "tracking_type" to "WEIGHT_REPS", "target_sets" to 3,
                "rep_min" to 8, "rep_max" to 12, "target_duration_seconds" to null).copy(version = BackupFormat.VERSION))
            db.execSQL("UPDATE session_exercises SET planned_id=7"); db.execSQL("UPDATE session_sets SET completed_at=1500")
            isolated { BackupData.validate(db, header(), "test", names) }
            listOf("UPDATE session_exercises SET planned_id=8" to "Exercício ligado a um planejado de outro treino",
                "INSERT INTO sessions(id,status,plan_name,workout_name,started_at,finished_at,workout_color) VALUES (2,'DRAFT','A','B',1,NULL,1); UPDATE session_planned_exercises SET session_id=2" to "Exercício ligado a um planejado de outro treino",
                "UPDATE session_planned_exercises SET muscle_groups='custom:00000000-0000-4000-8000-000000000009=100'" to "Grupo muscular desconhecido",
                "UPDATE session_planned_exercises SET rep_min=13" to null, "UPDATE session_planned_exercises SET target_duration_seconds=30" to FAILED_REQUIREMENT,
                "INSERT INTO session_planned_exercises SELECT 9, session_id, exercise_id, exercise_name, muscle_groups, primary_group, position, tracking_type, target_sets, rep_min, rep_max, NULL FROM session_planned_exercises" to "Posições duplicadas",
                "UPDATE session_exercises SET planned_id=NULL; UPDATE session_planned_exercises SET exercise_id=900000" to null,
                ).forEach { (mutation, reason) -> isolated {
                // O piso é o do arquivo original: uma referência acima dele também é recusada.
                val header = header()
                mutation.split("; ").forEach(db::execSQL)
                try { if (reason == null) assertRejects<IllegalArgumentException> { BackupData.validate(db, header, "test", names) }
                    else assertRejects<IllegalArgumentException>(reason) { BackupData.validate(db, header, "test", names) } }
                catch (error: AssertionError) { throw AssertionError(mutation, error) }
            } }
            isolated {
                db.execSQL("UPDATE sessions SET status='DRAFT', finished_at=NULL"); db.execSQL("UPDATE session_sets SET is_completed=0")
                assertRejects<IllegalArgumentException>("Horário em série não concluída") { BackupData.validate(db, header(), "test", names) }
            }
        }
    }
    /** UX-FB-40: parte de duas versões válidas e muda um campo por vez. */
    @Test fun rejectsInconsistentPlanVersions(): Unit = runBlocking {
        database.withTransaction {
            fun version(id: Int, start: Int, end: Int?) = row("plan_versions", "id" to id, "plan_id" to 1, "plan_name" to "A", "started_at" to start, "ended_at" to end,
                "is_baseline" to 0).copy(version = BackupFormat.VERSION)
            val exercise = row("plan_version_exercises", "id" to 1, "version_id" to 1, "exercise_id" to 1, "exercise_name" to "Remada", "muscle_groups" to "back=100",
                "primary_group" to "back", "target_sets" to 10).copy(version = BackupFormat.VERSION)
            BackupData.insert(db, completedSession().first())
            BackupData.insert(db, version(1, 1000, 2000)); BackupData.insert(db, version(2, 2000, null)); BackupData.insert(db, exercise)
            isolated { BackupData.validate(db, header(), "test", names) }
            listOf("UPDATE plan_versions SET ended_at=NULL" to "Mais de uma versão vigente do plano",
                "UPDATE plan_versions SET ended_at=999 WHERE id=1" to "Versão do plano com fim antes do início",
                "UPDATE plan_versions SET ended_at=2001 WHERE id=1" to "Versões do plano sobrepostas",
                "UPDATE plan_version_exercises SET muscle_groups='custom:00000000-0000-4000-8000-000000000009=100'" to "Grupo muscular desconhecido",
                "UPDATE plan_versions SET plan_id=900000" to "Piso de identidade inválido", "UPDATE plan_version_exercises SET exercise_id=900000" to "Piso de identidade inválido",
                ).forEach { (mutation, reason) -> isolated {
                val header = header(); db.execSQL(mutation)
                try { assertRejects<IllegalArgumentException>(reason) { BackupData.validate(db, header, "test", names) } }
                catch (error: AssertionError) { throw AssertionError(mutation, error) }
            } }
            for (change in listOf("target_sets" to 0, "version_id" to 0, "exercise_name" to " ", "muscle_groups" to "back=101", "primary_group" to "biceps")) isolated {
                try { assertRejects<IllegalArgumentException> { BackupData.insert(db, exercise.with("id" to 2).with("exercise_id" to 2).with(change)) } }
                catch (error: AssertionError) { throw AssertionError(change.toString(), error) }
            }
            isolated { BackupData.insert(db, exercise.with("id" to 2).with("exercise_id" to 2)) }
            for (change in listOf("started_at" to -1, "is_baseline" to 2, "plan_name" to " ")) isolated {
                try { assertRejects<IllegalArgumentException> { BackupData.insert(db, version(3, 0, 1).with(change)) } }
                catch (error: AssertionError) { throw AssertionError(change.toString(), error) }
            }
        }
    }
    /** UX-FB-21/22/23: cada caso parte de linhas v10 válidas e muda um único campo; o motivo da recusa é o da regra. */
    @Test fun rejectsInvalidGroupsFactorsPrimaryAndOverrides(): Unit = runBlocking {
        database.withTransaction {
            val key = "custom:00000000-0000-4000-8000-000000000001"
            val group = BackupRow("custom_muscle_groups", JsonObject(mapOf("id" to json(1), "key" to json(key), "name" to json("Lombar"), "is_archived" to json(0), "parent_key" to json(null))))
            val exercise = row("exercises", "id" to 5000, "name" to "Personalizado", "muscle_groups" to "back=100,$key=50", "description" to null,
                "user_note" to null, "is_custom" to 1, "native_key" to null, "tracking_type" to "WEIGHT_REPS", "is_unilateral" to 0, "equipment" to null,
                "is_alternating" to 0, "primary_group" to "back", "prefill_override" to null, "overrides" to "", "base_key" to "supino", "variation_key" to null, "variation_name" to "Meu tipo", "in_library" to 1, "traits" to "", "load_mode" to null).copy(version = BackupFormat.VERSION)
            isolated { BackupData.insert(db, group); BackupData.insert(db, exercise); BackupData.validate(db, header(), "test", names) }
            val factors = "Participação muscular inválida"; val primary = "Grupo principal fora dos grupos do exercício"
            listOf("muscle_groups" to "back,biceps" to factors, "muscle_groups" to "back=101" to factors, "muscle_groups" to "back=-1" to factors,
                "muscle_groups" to "back=0.5" to factors, "muscle_groups" to "back=100,back=50" to factors, "muscle_groups" to "inexistente=100" to factors,
                "muscle_groups" to "custom:lombar=100" to factors, "muscle_groups" to "biceps=50,back=100" to factors,
                "primary_group" to "biceps" to primary, "primary_group" to null to primary, "muscle_groups" to "" to primary,
                "overrides" to "nome" to "Campos alterados inválidos", "overrides" to "name,name" to "Campos alterados inválidos",
                "overrides" to "name" to "Só exercício nativo tem campos alterados").forEach { (change, reason) -> isolated {
                try { assertRejects<IllegalArgumentException>(reason) { BackupData.insert(db, exercise.with(change)) } }
                catch (error: AssertionError) { throw AssertionError(change.toString(), error) }
            } }
            listOf("key" to "back" to "Identidade de grupo muscular inválida", "key" to "custom:1" to "Identidade de grupo muscular inválida",
                "name" to " Lombar" to "Nome de grupo muscular inválido", "name" to "x".repeat(61) to "Nome de grupo muscular inválido",
                "is_archived" to 2 to FAILED_REQUIREMENT).forEach { (change, reason) -> isolated {
                assertRejects<IllegalArgumentException>(reason) { BackupData.insert(db, group.with(change)) }
            } }
            isolated {
                BackupData.insert(db, group)
                assertRejects<android.database.sqlite.SQLiteConstraintException> { BackupData.insert(db, group.with("id" to 2).with("name" to "Outro")) }
            }
            // Relações entre linhas: só depois de tudo inserido.
            isolated {
                BackupData.insert(db, exercise)
                assertRejects<IllegalArgumentException>("Grupo muscular desconhecido") { BackupData.validate(db, header(), "test", names) }
            }
            // UX-FB-34: um "Lombar" anterior ao subgrupo nativo continua válido; o principal precisa existir e ter um só nível.
            val child = group.with("id" to 2).with("key" to key.dropLast(1) + "2").with("name" to "Filho")
            // UX-FB-56: vale também em um grupo promovido e em Abdutores, que saiu das escolhas.
            for (parent in listOf("back", key, "brachialis", "abductors")) isolated {
                BackupData.insert(db, group); BackupData.insert(db, child.with("parent_key" to parent))
                BackupData.validate(db, header(), "test", names)
            }
            assertRejects<IllegalArgumentException>("Grupo principal inválido") { BackupData.insert(db, group.with("parent_key" to "costas")) }
            for ((parent, reason) in listOf("lats" to "Subgrupo dentro de outro subgrupo", key.dropLast(1) + "9" to "Grupo principal desconhecido",
                key.dropLast(1) + "2" to "Subgrupo dentro de outro subgrupo")) isolated {
                BackupData.insert(db, child.with("parent_key" to parent))
                assertRejects<IllegalArgumentException>(reason) { BackupData.validate(db, header(), "test", names) }
            }
            // Quem já tinha um grupo com o nome de um nativo que surgiu depois não pode perder o backup.
            for (name in listOf("Braquial", "Tibial anterior", "Manguito rotador", "Braquiorradial")) isolated {
                BackupData.insert(db, group.with("name" to name)); BackupData.validate(db, header(), "test", names)
            }
            for (name in listOf("COSTAS", "Triceps", "abdutores")) isolated {
                BackupData.insert(db, group.with("name" to name))
                assertRejects<IllegalArgumentException>("Nome de grupo muscular repetido") { BackupData.validate(db, header(), "test", names) }
            }
            isolated {
                BackupData.insert(db, group)
                BackupData.insert(db, group.with("id" to 2).with("key" to key.dropLast(1) + "2").with("name" to "lombár"))
                assertRejects<IllegalArgumentException>("Nome de grupo muscular repetido") { BackupData.validate(db, header(), "test", names) }
            }
        }
    }
    /** UX-FB-50: a participação revista em um arquivo que se diz do catálogo v9 não confere. */
    @Test fun reviewedMusclesDoNotMatchAnOlderCatalog(): Unit = runBlocking {
        database.withTransaction {
            assertRejects<IllegalArgumentException>("Exercício nativo diferente do catálogo") {
                BackupData.validate(db, header().copy(catalog = BackupFormat.catalogHash(9)), "test", names) }
        }
    }
    /** UX-FB-21: num nativo, cada campo só pode diferir do catálogo se estiver marcado como alterado. */
    @Test fun nativeFieldsMayDifferOnlyWhenMarkedAsEdited(): Unit = runBlocking {
        database.withTransaction {
            val id = db.query("SELECT id FROM exercises WHERE native_key = 'puxada_frontal'").use { it.moveToFirst(); it.getLong(0) }
            listOf("name = 'Meu nome'" to "name", "description = NULL" to "description", "muscle_groups = 'back=100', primary_group = 'back'" to "muscles",
                "muscle_groups = replace(muscle_groups, '=50', '=30')" to "muscles").forEach { (change, field) ->
                isolated {
                    db.execSQL("UPDATE exercises SET $change WHERE id = $id")
                    try { assertRejects<IllegalArgumentException>("Exercício nativo diferente do catálogo") { BackupData.validate(db, header(), "test", names) } }
                    catch (error: AssertionError) { throw AssertionError(change, error) }
                }
                isolated {
                    db.execSQL("UPDATE exercises SET $change, overrides = '$field' WHERE id = $id")
                    BackupData.validate(db, header(), "test", names)
                }
            }
            isolated {
                db.execSQL("UPDATE exercises SET tracking_type = 'TIME', overrides = 'name,description,equipment,execution,muscles,classification' WHERE id = $id")
                assertRejects<IllegalArgumentException>("Exercício nativo diferente do catálogo") { BackupData.validate(db, header(), "test", names) }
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
