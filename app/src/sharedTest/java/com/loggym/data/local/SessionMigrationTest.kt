package com.loggym.data.local

import android.content.Context
import androidx.room.Room
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.SupportSQLiteOpenHelper
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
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
    private fun migrate(version: Int) = runBlocking {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val name = "sprint2-migration-test.db"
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
        try {
            helper.writableDatabase.apply {
                execSQL("INSERT INTO exercises (id,name,muscle_groups,is_custom) VALUES (1,'Halter','',1)")
                execSQL("INSERT INTO plans (id,name,is_active,created_at) VALUES (1,'Plano',1,1000)")
                execSQL("INSERT INTO workouts (id,plan_id,name,position) VALUES (1,1,'A',0)")
                execSQL("INSERT INTO workout_exercises (id,workout_id,exercise_id,position,target_sets,rep_min,rep_max,rest_seconds) VALUES (1,1,1,0,3,8,12,90)")
                execSQL("INSERT INTO sessions (id,status,source_plan_id,plan_name,source_workout_id,workout_name,started_at,finished_at,rest_started_at,rest_ends_at) VALUES (1,'DRAFT',1,'Plano',1,'A',1000,NULL,1000,91000), (2,'COMPLETED',1,'Plano',1,'A',1000,2000,NULL,NULL)")
                execSQL("INSERT INTO session_exercises (id,session_id,exercise_id,exercise_name,muscle_groups,position,target_sets,rep_min,rep_max,rest_seconds) VALUES (1,1,1,'Halter','',0,3,8,12,90), (2,2,1,'Halter','',0,3,8,12,90)")
                execSQL("INSERT INTO session_sets (id,session_exercise_id,position,weight_kg,reps,is_completed) VALUES (1,1,0,22.5,8,1), (2,2,0,25,10,1)")
            }
        } finally { helper.close() }
        val db = Room.databaseBuilder(context, LogGymDatabase::class.java, name).addMigrations(MIGRATION_1_2, MIGRATION_2_3, MIGRATION_3_4, MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7, MIGRATION_7_8, MIGRATION_8_9).addCallback(BackupRevisionCallback()).build()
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
            assertNull(history.workoutColor)
            // 0.6.1: sem anotação nos treinos existentes.
            assertNull(history.exercises.single().note)
            assertNull(db.planDao().getWorkoutWithExercises(1)!!.workout.color)
            // v7: variação não informada, sem descanso entre lados e preenchimento conforme os ajustes.
            val item = history.exercises.single()
            assertNull(item.equipment); assertFalse(item.isAlternating); assertNull(item.target.sideRestSeconds)
            assertFalse(draft.restBetweenSides)
            val exercise = db.exerciseDao().getById(1)!!
            assertNull(exercise.equipment); assertFalse(exercise.isAlternating); assertNull(exercise.primaryGroup); assertNull(exercise.prefillOverride)
            assertEquals(250.0, repository.observeHistory().first().single().volumeKg!!, 0.0)
            // v8: série já concluída vale como os dois lados confirmados; nada é preenchido retroativamente.
            assertNull(set.confirmedSide); assertTrue(SetSide.entries.all(set::isConfirmed))
            assertNull(draft.restSetId); assertEquals(0, draft.halfDoneSetCount)
            // S19: os contadores começam em zero e só contam o que mudar depois.
            assertEquals(com.loggym.data.local.entity.BackupRevisionEntity(), db.backupRevisionDao().get())
            db.exerciseDao().updateUserNote(1, "Banco no 3")
            assertEquals(1L, db.backupRevisionDao().get()!!.catalog)
            db.openHelper.writableDatabase.query("PRAGMA foreign_key_check").use { assertFalse(it.moveToFirst()) }
        } finally { db.close(); context.deleteDatabase(name) }
    }
}
