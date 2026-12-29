package com.loggym.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.data.mapper.toPlanVersions
import com.loggym.data.repository.SessionRepositoryImpl
import com.loggym.domain.model.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.json.JSONObject
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import java.time.Clock

@RunWith(AndroidJUnit4::class)
class SessionMigrationTest {
    @Test fun migrationPreservesV1DraftHistoryAndForeignKeys() = migrate(1)
    @Test fun migrationPreservesV2DraftHistoryAndForeignKeys() = migrate(2)
    @Test fun migrationPreservesV3DraftHistoryAndForeignKeys() = migrate(3)
    @Test fun migrationPreservesV4DraftHistoryAndForeignKeys() = migrate(4)
    @Test fun migrationPreservesV5DraftHistoryAndForeignKeys() = migrate(5)
    @Test fun migrationPreservesV6DraftHistoryAndForeignKeys() = migrate(6)
    @Test fun migrationPreservesV7DraftHistoryAndForeignKeys() = migrate(7)
    @Test fun migrationPreservesV8DraftHistoryAndForeignKeys() = migrate(8)
    @Test fun migrationPreservesV9DraftHistoryAndForeignKeys() = migrate(9)
    @Test fun migrationPreservesV11DraftHistoryAndForeignKeys() = migrate(11)
    @Test fun migrationPreservesV12DraftHistoryAndForeignKeys() = migrate(12)
    @Test fun migrationPreservesV10DraftHistoryAndForeignKeys() = migrate(10)

    /** UX-FB-25: 9→10 troca índice e "automática" pela cor exata que cada divisão e treino exibia. */
    @Test fun migration9To10KeepsTheDisplayedWorkoutColors() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "s20-color-migration-test.db"
        createOld(context, name, 9) {
            execSQL("INSERT INTO plans (id,name,is_active,created_at) VALUES (1,'Plano',1,1000)")
            execSQL("INSERT INTO workouts (id,plan_id,name,position,color) VALUES (1,1,'A',0,5), (2,1,'B',1,NULL), (3,1,'C',17,NULL), (4,1,'D',3,99)")
            val sessions = listOf(
                "(1,1,'A',5)", "(2,2,'B',NULL)", "(3,3,'C',NULL)", "(4,NULL,'Removida',NULL)", "(5,99,'Sumiu',NULL)", "(6,NULL,'Fixa',19)")
            sessions.forEach { values ->
                val (id, source, workout, color) = values.trim('(', ')').split(',')
                execSQL("INSERT INTO sessions (id,status,source_plan_id,plan_name,source_workout_id,workout_name,started_at,finished_at,workout_color) " +
                    "VALUES ($id,'COMPLETED',1,'Plano',$source,$workout,1000,2000,$color)")
            }
        }
        val db = Room.databaseBuilder(context, LogGymDatabase::class.java, name).addMigrations(MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17).build()
        try {
            val workouts = db.planDao().getWorkoutWithExercises(1)!!.workout.color to (2L..4L).map { db.planDao().getWorkoutWithExercises(it)!!.workout.color }
            assertEquals(LegacyWorkoutColors.light[5], workouts.first)
            assertEquals(listOf(LegacyWorkoutColors.light[1], LegacyWorkoutColors.light[1], LegacyWorkoutColors.light[3]), workouts.second)
            val colors = (1L..6L).map { db.sessionDao().getSessionEntity(it)!!.workoutColor }
            assertEquals(listOf(LegacyWorkoutColors.light[5], LegacyWorkoutColors.light[1], LegacyWorkoutColors.light[1],
                LegacyWorkoutColors.toRgb(null, null, "Removida"), LegacyWorkoutColors.toRgb(null, null, "Sumiu"), LegacyWorkoutColors.light[19]), colors)
            // A mesma regra da tela antes da migração (índice gravado, posição da divisão de origem, senão o nome).
            assertEquals(LegacyWorkoutColors.light[Math.floorMod("removida".hashCode().toLong() * 2_654_435_761L, 16L).toInt()], colors[3])
        } finally { db.close(); context.deleteDatabase(name) }
    }

    /** S21: 10→11 dá os fatores padrão pelo principal gravado, não inventa grupo nem toca no resto da base. */
    @Test fun migration10To11AddsDefaultFactorsAndKeepsEverythingElse() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "s21-muscles-migration-test.db"
        createOld(context, name, 10) {
            execSQL("""INSERT INTO exercises (id,name,muscle_groups,is_custom,native_key,is_unilateral,equipment,primary_group,user_note) VALUES
                (1,'Puxada','back,biceps',0,'puxada_frontal',0,'cable','back','Banco 3'), (2,'Rosca','biceps,forearms',1,NULL,1,'dumbbell','forearms',NULL),
                (3,'Sem principal','chest,triceps',1,NULL,0,NULL,NULL,NULL), (4,'Sem grupo','',1,NULL,0,NULL,NULL,NULL), (5,'Principal de fora','quads',1,NULL,0,NULL,'chest',NULL)""")
            execSQL("INSERT INTO sessions (id,status,plan_name,workout_name,started_at,finished_at,is_partial,workout_color) VALUES (1,'COMPLETED','P','A',1000,2000,1,1193046), (2,'DRAFT','P','A',3000,NULL,0,1193046)")
            execSQL("""INSERT INTO session_exercises (id,session_id,exercise_id,exercise_name,muscle_groups,position,target_sets,rep_min,rep_max,rest_seconds,is_unilateral,equipment,note) VALUES
                (1,1,2,'Rosca antiga','biceps,forearms',0,3,8,12,90,1,'dumbbell','anotação'), (2,1,99,'Excluído','shoulders,triceps',1,3,8,12,90,0,'cables',NULL), (3,2,NULL,'Sem nada','',0,3,8,12,90,0,NULL,NULL)""")
            execSQL("INSERT INTO session_sets (id,session_exercise_id,position,weight_kg,reps,is_completed,sides_split,weight_kg_right,reps_right) VALUES (1,1,0,20,10,1,1,18,8), (2,2,0,25,10,1,0,NULL,NULL), (3,3,0,NULL,NULL,0,0,NULL,NULL)")
        }
        fun columns(db: SupportSQLiteDatabase, sql: String) = db.query(sql).use { c ->
            buildList { while (c.moveToNext()) add(List(c.columnCount) { if (c.isNull(it)) null else c.getString(it) }) }
        }
        val db = Room.databaseBuilder(context, LogGymDatabase::class.java, name).addMigrations(MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17).build()
        try {
            val sql = db.openHelper.writableDatabase
            assertEquals(listOf(listOf("back=100,biceps=50", "back"), listOf("biceps=50,forearms=100", "forearms"), listOf("chest=100,triceps=50", "chest"),
                listOf("", null), listOf("quads=100", "quads")), columns(sql, "SELECT muscle_groups, primary_group FROM exercises ORDER BY id"))
            assertEquals(listOf(listOf("biceps=100,forearms=50", "biceps"), listOf("shoulders=100,triceps=50", "shoulders"), listOf("", null)),
                columns(sql, "SELECT muscle_groups, primary_group FROM session_exercises ORDER BY id"))
            assertEquals(List(5) { listOf("") }, columns(sql, "SELECT overrides FROM exercises"))
            assertEquals(0, columns(sql, "SELECT * FROM custom_muscle_groups").size)
            assertEquals(listOf("Puxada", "puxada_frontal", "cable", "Banco 3"), columns(sql, "SELECT name, native_key, equipment, user_note FROM exercises WHERE id = 1").single())
            assertEquals(listOf("2", "Rosca antiga", "1", "dumbbell", "anotação"), columns(sql, "SELECT exercise_id, exercise_name, is_unilateral, equipment, note FROM session_exercises WHERE id = 1").single())
            assertEquals(listOf("1", "10", "1", "8"), columns(sql, "SELECT weight_kg = 20, reps, weight_kg_right = 18, reps_right FROM session_sets WHERE id = 1").single())
            assertEquals(listOf(listOf("COMPLETED", "1", "1193046"), listOf("DRAFT", "0", "1193046")), columns(sql, "SELECT status, is_partial, workout_color FROM sessions ORDER BY id"))
        } finally { db.close(); context.deleteDatabase(name) }
    }
    /** Séries do mesmo exercício somadas entre divisões; sem plano ativo não há o que registrar. */
    @Test fun migration12To13RecordsOnlyTheActivePlan() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "plan-version-migration-test.db"
        for (active in listOf(true, false)) {
            createOld(context, name, 12) {
                execSQL("INSERT INTO exercises (id,name,muscle_groups,primary_group,is_custom) VALUES (1,'Remada','back=100,biceps=50','back',1), (2,'Supino','chest=100','chest',1)")
                execSQL("INSERT INTO plans (id,name,is_active,created_at) VALUES (1,'Ativo',${if (active) 1 else 0},1000), (2,'Parado',0,1000)")
                execSQL("INSERT INTO workouts (id,plan_id,name,position,color) VALUES (1,1,'A',0,1), (2,1,'B',1,1), (3,2,'C',0,1)")
                execSQL("INSERT INTO workout_exercises (id,workout_id,exercise_id,position,target_sets,rep_min,rep_max,rest_seconds) VALUES (1,1,1,0,4,8,12,90), (2,2,1,0,3,8,12,90), (3,2,2,1,2,8,12,90), (4,3,2,0,9,8,12,90)")
            }
            val db = Room.databaseBuilder(context, LogGymDatabase::class.java, name).addMigrations(MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17).build()
            try {
                val versions = db.planVersionDao().observeRows().first().toPlanVersions()
                assertEquals(if (active) listOf("Ativo" to listOf(1L to 7, 2L to 2)) else emptyList<Any>(),
                    versions.map { v -> v.planName to v.exercises.sortedBy { it.exerciseId }.map { it.exerciseId to it.targetSets } })
                if (active) assertEquals(MuscleParticipations(mapOf(MuscleGroup.BACK to 100, MuscleGroup.BICEPS to 50), MuscleGroup.BACK), versions.single().exercises.single { it.exerciseId == 1L }.muscles)
            } finally { db.close(); context.deleteDatabase(name) }
        }
    }
    /** UX-FB-30: pai e tipo para todos; só sai o que não tem uso algum e nada do que foi treinado ou planejado muda. */
    @Test fun migration13To14GivesEveryExerciseABaseAndKeepsHistory() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "exercise-base-migration-test.db"
        createOld(context, name, 13) {
            execSQL("""INSERT INTO exercises (id,name,muscle_groups,primary_group,description,is_custom,native_key,equipment,overrides,user_note) VALUES
                (1,'Supino reto com barra','chest=100','chest','d',0,'supino_reto','barbell','',NULL), (2,'Supino reto com halteres','chest=100','chest','d',0,'supino_reto_halteres','dumbbells','',NULL),
                (3,'Puxada frontal','back=100','back','d',0,'puxada_frontal','cable','',NULL), (4,'Rosca martelo','biceps=100','biceps','d',0,'rosca_martelo','dumbbells','','nota'),
                (5,'Meu supino','chest=100,triceps=30','chest',NULL,1,NULL,'barbell','',NULL), (6,'Supino','chest=100','chest',NULL,1,NULL,NULL,'',NULL),
                (7,'Editado','quads=100','quads','d',0,'leg_press','machine','name',NULL)""")
            execSQL("INSERT INTO plans (id,name,is_active,created_at) VALUES (1,'Plano',0,1000)")
            execSQL("INSERT INTO workouts (id,plan_id,name,position,color) VALUES (1,1,'A',0,1)")
            execSQL("INSERT INTO workout_exercises (id,workout_id,exercise_id,position,target_sets,rep_min,rep_max,rest_seconds) VALUES (1,1,1,0,3,8,12,90)")
            execSQL("INSERT INTO sessions (id,status,plan_name,workout_name,started_at,finished_at,is_partial,workout_color) VALUES (1,'COMPLETED','P','A',1000,2000,0,1)")
            execSQL("INSERT INTO session_exercises (id,session_id,exercise_id,exercise_name,muscle_groups,primary_group,position,target_sets,rep_min,rep_max,rest_seconds,equipment) VALUES (1,1,2,'Supino antigo','chest=100','chest',0,3,8,12,90,'dumbbells'), (2,1,5,'Meu supino','chest=100','chest',1,3,8,12,90,'barbell')")
            execSQL("INSERT INTO session_sets (id,session_exercise_id,position,weight_kg,reps,is_completed) VALUES (1,1,0,20,10,1), (2,2,0,30,8,1)")
        }
        fun open(callback: Boolean) = Room.databaseBuilder(context, LogGymDatabase::class.java, name).addMigrations(MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17)
            .apply { if (callback) addCallback(NativeExerciseSeedCallback()) }.build()
        try {
            val bare = open(callback = false)
            val rows = bare.exerciseDao().getAll().associateBy { it.id }
            assertEquals((1L..7L).toSet(), rows.keys)
            assertEquals(mapOf(1L to true, 2L to false, 3L to false, 4L to true, 5L to true, 6L to true, 7L to true), rows.mapValues { it.value.inLibrary })
            assertEquals(listOf("supino" to "reto", "supino" to "reto", "puxada_vertical" to "frontal", "rosca_de_biceps" to "martelo"), (1L..4L).map { rows.getValue(it).baseKey to rows.getValue(it).variationKey })
            // Personalizados não são unidos pelo nome, nem entre si nem com um pai do catálogo.
            val bases = bare.exerciseDao().getCustomBases().associate { it.key to it.name }
            assertEquals(listOf("Meu supino", "Supino"), listOf(5L, 6L).map { bases[rows.getValue(it).baseKey] })
            assertEquals(MuscleParticipations(mapOf(MuscleGroup.CHEST to 100, MuscleGroup.TRICEPS to 30), MuscleGroup.CHEST), rows.getValue(5).muscles)
            val sessions = SessionRepositoryImpl(bare, bare.sessionDao(), bare.planDao(), Clock.systemUTC(), com.loggym.FakeUserPreferences())
            val before = sessions.observeSession(1).first()!!
            assertEquals(listOf(2L, 5L), before.exercises.map { it.exerciseId })
            bare.close()
            val db = open(callback = true)
            assertEquals("só o nativo sem uso sai", (1L..7L).toSet() - 3L, db.exerciseDao().getAll().map { it.id }.toSet())
            assertEquals(1L, db.planDao().getWorkoutWithExercises(1)!!.exercises.single().exercise.id)
            assertEquals(before, SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), Clock.systemUTC(), com.loggym.FakeUserPreferences()).observeSession(1).first())
            db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
            db.close()
        } finally { context.deleteDatabase(name) }
    }

    /** UX-FB-42: a tabela nova entra vazia e nada do que existia muda, inclusive o equipamento já escolhido. */
    @Test fun migration14To15AddsBaseNotesAndKeepsExercises() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "base-note-migration-test.db"
        createOld(context, name, 14) {
            execSQL("""INSERT INTO exercises (id,name,muscle_groups,primary_group,is_custom,native_key,equipment,overrides,user_note,base_key,variation_name,in_library) VALUES
                (1,'Leg press','quads=100','quads',0,'leg_press','machine','','banco 4','leg_press',NULL,1), (2,'Meu','biceps=100','biceps',1,NULL,'machine','',NULL,'base:a','Em pé',1)""")
            execSQL("INSERT INTO custom_exercise_bases (id,`key`,name) VALUES (1,'base:a','Meu pai')")
        }
        val db = Room.databaseBuilder(context, LogGymDatabase::class.java, name).addMigrations(MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17).build()
        try {
            val rows = db.exerciseDao().getAll().associateBy { it.id }
            assertEquals(listOf("banco 4", null), listOf(1L, 2L).map { rows.getValue(it).userNote })
            assertTrue(rows.values.all { it.equipment == com.loggym.domain.model.Equipment.MACHINE })
            assertEquals(MuscleParticipations.of(MuscleGroup.QUADS), rows.getValue(1).muscles)
            assertEquals(listOf("Meu pai"), db.exerciseDao().getCustomBases().map { it.name })
            assertTrue(db.exerciseDao().observeBaseNotes().first().isEmpty())
            db.exerciseDao().insertBaseNote(com.loggym.data.local.entity.ExerciseBaseNoteEntity(baseKey = "leg_press", note = "n"))
            assertEquals("n", db.exerciseDao().getBaseNote("leg_press"))
        } finally { db.close(); context.deleteDatabase(name) }
    }

    /**
     * UX-FB-48: o tipo que dizia a pegada vira tipo e característica, no nativo e no que a pessoa criou. Ids, nomes, plano e
     * histórico ficam, nada é unido, e o que já era só "Baixa" recebe o que o catálogo dizia dele, nunca uma pegada inventada.
     */
    @Test fun migration15To16SeparatesTraitsWithoutMergingAnything() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "variation-traits-migration-test.db"
        createOld(context, name, 15) {
            execSQL("""INSERT INTO exercises (id,name,muscle_groups,primary_group,description,is_custom,native_key,equipment,is_unilateral,overrides,base_key,variation_key,variation_name,in_library) VALUES
                (1,'Remada baixa na polia','back=100','back','d',0,'remada_baixa','cable',0,'','remada','baixa',NULL,1), (2,'Minha baixa supinada','back=100','back',NULL,1,NULL,'machine',0,'','remada','baixa_supinada',NULL,1),
                (3,'Minha baixa','back=100','back',NULL,1,NULL,'machine',0,'','remada','baixa',NULL,1), (4,'Cavalinho','back=100','back',NULL,1,NULL,'machine',0,'','remada','cavalinho_com_apoio',NULL,1),
                (5,'Barra','back=100','back',NULL,1,NULL,'band',0,'','barra_fixa','supinada',NULL,1), (6,'Livre','back=100','back',NULL,1,NULL,'cable',0,'','remada',NULL,'Supinada',1),
                (7,'Puxada editada','back=100','back','d',0,'puxada_frontal_supinada','machine',0,'name,equipment','puxada_vertical','supinada',NULL,1),
                (8,'Minha baixa de um braço','back=100','back',NULL,1,NULL,'machine',1,'','remada','baixa',NULL,1)""")
            execSQL("INSERT INTO plans (id,name,is_active,created_at) VALUES (1,'Plano',0,1000)")
            execSQL("INSERT INTO workouts (id,plan_id,name,position,color) VALUES (1,1,'A',0,1)")
            execSQL("INSERT INTO workout_exercises (id,workout_id,exercise_id,position,target_sets,rep_min,rep_max,rest_seconds) VALUES (1,1,2,0,3,8,12,90), (2,1,3,1,3,8,12,90)")
            execSQL("INSERT INTO sessions (id,status,plan_name,workout_name,started_at,finished_at,is_partial,workout_color) VALUES (1,'COMPLETED','P','A',1000,2000,0,1)")
            execSQL("INSERT INTO session_exercises (id,session_id,exercise_id,exercise_name,muscle_groups,primary_group,position,target_sets,rep_min,rep_max,rest_seconds,equipment) VALUES (1,1,2,'Minha baixa supinada','back=100','back',0,3,8,12,90,'machine'), (2,1,3,'Minha baixa','back=100','back',1,3,8,12,90,'machine')")
            execSQL("INSERT INTO session_sets (id,session_exercise_id,position,weight_kg,reps,is_completed) VALUES (1,1,0,20,10,1), (2,2,0,30,8,1)")
        }
        fun open(callback: Boolean) = Room.databaseBuilder(context, LogGymDatabase::class.java, name).addMigrations(MIGRATION_15_16, MIGRATION_16_17)
            .apply { if (callback) addCallback(NativeExerciseSeedCallback()) }.build()
        try {
            val bare = open(callback = false)
            val rows = bare.exerciseDao().getAll().associateBy { it.id }
            assertEquals(mapOf(1L to ("baixa" to "handle=triangle"), 2L to ("baixa" to "grip=supinated"), 3L to ("baixa" to "handle=triangle"), 4L to ("cavalinho_com_apoio" to ""),
                5L to ("tradicional" to "grip=supinated"), 6L to (null to ""), 7L to ("frontal" to "grip=supinated"),
                // UX-FB-59: o triângulo é do exercício de dois braços.
                8L to ("baixa" to "")), rows.mapValues { it.value.variationKey to it.value.traits.encode() })
            assertEquals("Supinada", rows.getValue(6).variationName)
            assertEquals(8, rows.values.map { it.combination }.toSet().size)
            assertEquals(listOf("Minha baixa supinada", "Minha baixa"), listOf(2L, 3L).map { rows.getValue(it).name })
            val before = SessionRepositoryImpl(bare, bare.sessionDao(), bare.planDao(), Clock.systemUTC(), com.loggym.FakeUserPreferences()).observeSession(1).first()!!
            assertEquals(listOf(2L, 3L), before.exercises.map { it.exerciseId })
            assertEquals(listOf(2L, 3L), bare.planDao().getWorkoutWithExercises(1)!!.exercises.map { it.exercise.id })
            bare.close()
            // Abrir o app alinha o catálogo, sem refazer a conversão nem mexer no que a pessoa criou ou editou.
            repeat(2) {
                val db = open(callback = true)
                assertEquals(rows.mapValues { (_, row) -> Triple(row.combination, row.name, row.overrides) }, db.exerciseDao().getAll().associate { it.id to Triple(it.combination, it.name, it.overrides) })
                assertEquals(before, SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), Clock.systemUTC(), com.loggym.FakeUserPreferences()).observeSession(1).first())
                db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
                db.close()
            }
        } finally { context.deleteDatabase(name) }
    }

    /** Cria a base no esquema [version] exportado e grava [seed] sem migrações. */
    /**
     * UX-FB-60: 16→17 cria o jeito de anotar a carga, sem escolher nenhum, e deixa os treinos feitos com o equipamento e a execução que o
     * app já mostrava. Nomes, séries, músculos do dia, datas, plano e o que a pessoa ajustou não mudam, nem ao abrir de novo.
     */
    @Test fun migration16To17FreezesHistoryWithTheVolumesAlreadyShown() = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "load-mode-migration-test.db"
        createOld(context, name, 16) {
            execSQL("""INSERT INTO exercises (id,name,muscle_groups,primary_group,description,is_custom,native_key,equipment,is_unilateral,overrides,base_key,variation_key,variation_name,in_library,traits) VALUES
                (1,'Crossover','chest_mid_lower=100','chest_mid_lower','d',0,'crossover','cables',0,'','crucifixo','crossover',NULL,1,''),
                (2,'Minha remada','lats=100,upper_back=50','lats',NULL,1,NULL,'dumbbells',0,'','remada','baixa',NULL,1,'feet=wide,grip=neutral'),
                (3,'Rosca minha','upper_back=100','upper_back','d',0,'rosca_direta','dumbbells',0,'equipment,muscles','rosca_de_biceps','direta',NULL,1,'')""")
            execSQL("INSERT INTO plans (id,name,is_active,created_at) VALUES (1,'Plano',1,1000)"); execSQL("INSERT INTO workouts (id,plan_id,name,position,color) VALUES (1,1,'A',0,1)")
            execSQL("INSERT INTO workout_exercises (id,workout_id,exercise_id,position,target_sets,rep_min,rep_max,rest_seconds) VALUES (1,1,2,0,3,8,12,90)")
            execSQL("INSERT INTO sessions (id,status,plan_name,workout_name,started_at,finished_at,is_partial,workout_color) VALUES (1,'COMPLETED','P','A',1000,2000,0,1)")
            execSQL("""INSERT INTO session_exercises (id,session_id,exercise_id,exercise_name,muscle_groups,primary_group,position,target_sets,rep_min,rep_max,rest_seconds,equipment,is_unilateral) VALUES
                (1,1,1,'Crossover antigo','chest=100','chest',0,3,8,12,90,'cable',0), (2,1,2,'Minha remada','back=100','back',1,3,8,12,90,'dumbbells',0),
                (3,1,3,'Rosca minha','biceps=100','biceps',2,3,8,12,90,'barbell',0), (4,1,99,'Excluído','quads=100','quads',3,3,8,12,90,'barbell',1)""")
            execSQL("INSERT INTO session_sets (id,session_exercise_id,position,weight_kg,reps,is_completed) VALUES (1,1,0,20,10,1), (2,2,0,30,8,1), (3,3,0,10,10,1), (4,4,0,5,10,1)")
        }
        fun open(callback: Boolean) = Room.databaseBuilder(context, LogGymDatabase::class.java, name).addMigrations(MIGRATION_16_17).apply { if (callback) addCallback(NativeExerciseSeedCallback()) }.build()
        try {
            val bare = open(false)
            val rows = bare.exerciseDao().getAll().associateBy { it.id }
            assertEquals(listOf(null, null, null), (1L..3L).map { rows.getValue(it).loadMode }); assertEquals("feet=wide,grip=neutral", rows.getValue(2).traits.encode())
            assertEquals(mapOf(MuscleGroup.LATS to 100, MuscleGroup.UPPER_BACK to 50), rows.getValue(2).muscles.factors)
            suspend fun read(db: LogGymDatabase) = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), Clock.systemUTC(), com.loggym.FakeUserPreferences()).let { it.observeSession(1).first()!! to it.observeHistory().first().single().volumeKg }
            val before = read(bare)
            assertEquals(listOf(Equipment.CABLES, Equipment.DUMBBELLS, Equipment.DUMBBELLS, Equipment.BARBELL), before.first.exercises.map { it.equipment })
            assertEquals("Duas polias, halteres, o equipamento que a pessoa pôs e um excluído", 400.0 + 480.0 + 200.0 + 100.0, before.second!!, 0.0)
            assertEquals(listOf("Crossover antigo", "Minha remada", "Rosca minha", "Excluído"), before.first.exercises.map { it.name })
            assertEquals(listOf(MuscleGroup.CHEST, MuscleGroup.BACK, MuscleGroup.BICEPS, MuscleGroup.QUADS), before.first.exercises.map { it.muscles.primary })
            assertEquals(listOf(20.0 to 10, 30.0 to 8, 10.0 to 10, 5.0 to 10), before.first.exercises.map { it.sets.single().let { set -> set.weightKg to set.reps } })
            bare.close()
            repeat(2) {
                val db = open(true)
                assertEquals(before, read(db)); assertEquals(listOf(2L), db.planDao().getWorkoutWithExercises(1)!!.exercises.map { it.exercise.id })
                val opened = db.exerciseDao().getAll().associateBy { it.id }
                assertEquals("O que a pessoa marcou fica", mapOf(MuscleGroup.UPPER_BACK to 100), opened.getValue(3).muscles.factors); assertEquals(rows.getValue(2), opened.getValue(2))
                db.close()
            }
        } finally { context.deleteDatabase(name) }
    }

    private fun createOld(context: Context, name: String, version: Int, seed: SupportSQLiteDatabase.() -> Unit) {
        context.deleteDatabase(name)
        val schemaPath = "com.loggym.data.local.LogGymDatabase/$version.json"
        val stream = try { androidx.test.platform.app.InstrumentationRegistry.getInstrumentation().context.assets.open(schemaPath) } catch (_: java.io.IOException) {
            requireNotNull(javaClass.classLoader!!.getResourceAsStream(schemaPath))
        }
        val schema = stream.bufferedReader().use { JSONObject(it.readText()).getJSONObject("database") }
        val helper = FrameworkSQLiteOpenHelperFactory().create(
            SupportSQLiteOpenHelper.Configuration.builder(context).name(name).callback(
                object : SupportSQLiteOpenHelper.Callback(version) {
                    override fun onCreate(db: SupportSQLiteDatabase) {
                        val entities = schema.getJSONArray("entities")
                        for (i in 0 until entities.length()) {
                            val entity = entities.getJSONObject(i)
                            val table = entity.getString("tableName")
                            db.execSQL(entity.getString("createSql").replace("\${TABLE_NAME}", table))
                            val indices = entity.optJSONArray("indices") ?: org.json.JSONArray()
                            for (j in 0 until indices.length()) db.execSQL(indices.getJSONObject(j)
                                .getString("createSql").replace("\${TABLE_NAME}", table))
                        }
                        val setup = schema.getJSONArray("setupQueries")
                        for (i in 0 until setup.length()) db.execSQL(setup.getString(i))
                    }
                    override fun onUpgrade(db: SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit
                },
            ).build(),
        )
        try { helper.writableDatabase.seed() } finally { helper.close() }
    }

    private fun migrate(version: Int) = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "sprint2-migration-test.db"
        val before = System.currentTimeMillis()
        createOld(context, name, version) {
                execSQL("INSERT INTO exercises (id,name,muscle_groups,is_custom) VALUES (1,'Halter','',1)")
                execSQL("INSERT INTO plans (id,name,is_active,created_at) VALUES (1,'Plano',1,1000)")
                execSQL("INSERT INTO workouts (id,plan_id,name,position) VALUES (1,1,'A',0)")
                execSQL("INSERT INTO workout_exercises (id,workout_id,exercise_id,position,target_sets,rep_min,rep_max,rest_seconds) VALUES (1,1,1,0,3,8,12,90)")
                execSQL("INSERT INTO sessions (id,status,source_plan_id,plan_name,source_workout_id,workout_name,started_at,finished_at,rest_started_at,rest_ends_at) VALUES (1,'DRAFT',1,'Plano',1,'A',1000,NULL,1000,91000), (2,'COMPLETED',1,'Plano',1,'A',1000,2000,NULL,NULL)")
                execSQL("INSERT INTO session_exercises (id,session_id,exercise_id,exercise_name,muscle_groups,position,target_sets,rep_min,rep_max,rest_seconds) VALUES (1,1,1,'Halter','',0,3,8,12,90), (2,2,1,'Halter','',0,3,8,12,90)")
                execSQL("INSERT INTO session_sets (id,session_exercise_id,position,weight_kg,reps,is_completed) VALUES (1,1,0,22.5,8,1), (2,2,0,25,10,1)")
                // A v10 já gravava a cor em RGB.
                if (version >= 10) for ((table, column) in listOf("workouts" to "color", "sessions" to "workout_color")) execSQL("UPDATE $table SET $column = ${0x3F51B5}")
        }
        val db = Room.databaseBuilder(context, LogGymDatabase::class.java, name).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9, MIGRATION_9_10, MIGRATION_10_11, MIGRATION_11_12, MIGRATION_12_13, MIGRATION_13_14, MIGRATION_14_15, MIGRATION_15_16, MIGRATION_16_17).addCallback(BackupRevisionCallback()).build()
        try {
            val repository = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), Clock.systemUTC(), com.loggym.FakeUserPreferences())
            val draft = repository.observeDraft().first()!!
            assertEquals(1L, draft.id)
            assertEquals(22.5, draft.exercises.single().sets.single().weightKg!!, 0.0)
            assertEquals(TrackingType.WEIGHT_REPS, draft.exercises.single().trackingType)
            assertEquals(91000L, draft.restTimer!!.endsAt.toEpochMilli())
            val history = repository.observeSession(2).first()!!
            assertEquals(SessionStatus.COMPLETED, history.status)
            assertEquals(25.0, history.exercises.single().sets.single().weightKg!!, 0.0)
            assertEquals(2000L, history.finishedAt!!.toEpochMilli())
            // S15: treinos anteriores à migração 3→4 continuam completos.
            assertFalse(history.isPartial)
            assertFalse(repository.observeHistory().first().single().isPartial)
            assertEquals(3, db.planDao().getWorkoutWithExercises(1)!!.exercises.single().workoutExercise.targetSets)
            // S16: colunas novas entram neutras — bilateral, sem divisão por lado, sem cronômetro e cor automática.
            val set = history.exercises.single().sets.single()
            assertFalse(history.exercises.single().isUnilateral)
            assertFalse(set.sidesSplit)
            assertNull(set.weightKgRight); assertNull(set.repsRight); assertNull(set.durationSecondsRight)
            assertNull(draft.setTimer)
            // UX-FB-25: a cor automática vira o RGB que já era exibido (1ª divisão do plano).
            assertEquals(0x3F51B5, history.workoutColor)
            // 0.6.1: sem anotação nos treinos existentes.
            assertNull(history.exercises.single().note)
            assertEquals(0x3F51B5, db.planDao().getWorkoutWithExercises(1)!!.workout.color)
            // v7: variação não informada, sem descanso entre lados e preenchimento conforme os ajustes.
            val item = history.exercises.single()
            assertNull(item.equipment); assertFalse(item.isAlternating); assertNull(item.target.sideRestSeconds)
            assertFalse(draft.restBetweenSides)
            val exercise = db.exerciseDao().getById(1)!!
            assertNull(exercise.equipment); assertFalse(exercise.isAlternating); assertNull(exercise.primaryGroup); assertNull(exercise.prefillOverride)
            assertEquals(250.0, repository.observeHistory().first().single().volumeKg!!, 0.0)
            // v8: série já concluída vale como os dois lados confirmados; nada é preenchido retroativamente.
            // UX-FB-35: o que já existia, inclusive o rascunho aberto, fica sem o dado, e não como "nada previsto".
            assertTrue(repository.getPlannedExercises(1).isEmpty() && repository.getPlannedExercises(2).isEmpty())
            assertNull(draft.exercises.single().plannedId); assertNull(item.plannedId)
            assertNull(set.completedAt); assertNull(draft.exercises.single().sets.single().completedAt)
            assertNull(set.confirmedSide); assertTrue(SetSide.entries.all(set::isConfirmed))
            assertNull(draft.restSetId); assertEquals(0, draft.halfDoneSetCount)
            // S19: os contadores começam em zero e só contam o que mudar depois.
            assertEquals(com.loggym.data.local.entity.BackupRevisionEntity(), db.backupRevisionDao().get())
            db.exerciseDao().updateUserNote(1, "Banco no 3")
            assertEquals(1L, db.backupRevisionDao().get()!!.catalog)
            // UX-FB-40: o plano ativo vira a versão inicial, com a data da atualização.
            val version = db.planVersionDao().observeRows().first().toPlanVersions().single()
            assertEquals(listOf(1L, "Plano", 3, null), listOf(version.planId, version.planName, version.totalSets, version.endedAt))
            assertTrue(version.startedAt.toEpochMilli() >= before)
            db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
