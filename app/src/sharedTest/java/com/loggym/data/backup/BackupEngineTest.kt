package com.loggym.data.backup

import com.loggym.domain.model.WeekStart

import com.loggym.FAILED_REQUIREMENT
import com.loggym.assertRejects
import com.loggym.data.seed.NativeExercises
import android.content.Context
import androidx.room.Room
import androidx.room.withTransaction
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.data.mapper.toDomain
import com.loggym.data.local.*
import com.loggym.data.preferences.DataStoreDraftTimerStore
import com.loggym.data.preferences.DataStoreUserPreferencesRepository
import com.loggym.data.repository.*
import com.loggym.domain.backup.*
import com.loggym.domain.model.*
import com.loggym.domain.repository.*
import com.loggym.domain.logic.SetValues
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.first
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import java.io.IOException
import java.time.*
import java.util.UUID
import kotlinx.serialization.json.*

@RunWith(AndroidJUnit4::class)
class BackupEngineTest {
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    private lateinit var db: LogGymDatabase
    private lateinit var preferences: DataStoreUserPreferencesRepository
    private lateinit var draftTimerStore: DataStoreDraftTimerStore
    private lateinit var coordinator: PersistenceCoordinator
    private lateinit var engine: BackupEngine
    private lateinit var plans: PlanRepositoryImpl
    private lateinit var sessions: SessionRepositoryImpl
    private lateinit var exercises: ExerciseRepositoryImpl
    private lateinit var store: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>
    private lateinit var timerDataStore: androidx.datastore.core.DataStore<androidx.datastore.preferences.core.Preferences>
    private val clock = Clock.fixed(Instant.parse("2026-01-01T12:00:00Z"), ZoneOffset.UTC)
    private val name = "backup-test-${UUID.randomUUID()}.db"
    private val tokens = mutableListOf<String>()
    private var preferenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private fun token() = UUID.randomUUID().toString().also { tokens.add(it) }
    @Before fun setup() = runBlocking {
        coordinator = PersistenceCoordinator()
        db = Room.databaseBuilder(context, LogGymDatabase::class.java, name).addCallback(BackupRevisionCallback()).addCallback(FullLibrary.Callback()).addCallback(NativeExerciseSeedCallback()).build()
        store = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(scope = preferenceScope) {
            java.io.File(context.filesDir, "$name.preferences_pb")
        }
        timerDataStore = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(scope = preferenceScope) {
            java.io.File(context.filesDir, "$name-timer.preferences_pb")
        }
        preferences = DataStoreUserPreferencesRepository(store, coordinator)
        draftTimerStore = DataStoreDraftTimerStore(timerDataStore, coordinator, preferenceScope)
        preferences.replace(PersistedPreferences(UserSettings(), true))
        engine = BackupEngine(context, db, preferences, coordinator, clock, draftTimerStore)
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock, coordinator)
        sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, preferences, coordinator, draftTimerStore)
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao(), coordinator)
    }
    private suspend fun restart() {
        db.close()
        preferenceScope.coroutineContext[Job]!!.cancelAndJoin()
        preferenceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
        store = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(scope = preferenceScope) {
            java.io.File(context.filesDir, "$name.preferences_pb")
        }
        timerDataStore = androidx.datastore.preferences.core.PreferenceDataStoreFactory.create(scope = preferenceScope) {
            java.io.File(context.filesDir, "$name-timer.preferences_pb")
        }
        coordinator = PersistenceCoordinator()
        db = Room.databaseBuilder(context, LogGymDatabase::class.java, name).build()
        preferences = DataStoreUserPreferencesRepository(store, coordinator)
        draftTimerStore = DataStoreDraftTimerStore(timerDataStore, coordinator, preferenceScope)
        engine = BackupEngine(context, db, preferences, coordinator, clock, draftTimerStore)
        engine.recover()
        plans = PlanRepositoryImpl(db, db.planDao(), db.exerciseDao(), clock, coordinator)
        sessions = SessionRepositoryImpl(db, db.sessionDao(), db.planDao(), clock, preferences, coordinator, draftTimerStore)
        exercises = ExerciseRepositoryImpl(db, db.exerciseDao(), coordinator)
    }
    @After fun close() {
        db.close(); context.deleteDatabase(name)
        preferenceScope.cancel()
        java.io.File(context.filesDir, "$name.preferences_pb").delete()
        java.io.File(context.filesDir, "$name-timer.preferences_pb").delete()
        tokens.forEach { t -> listOf("import", "export", "undo").forEach { engine.file(t, it).delete() } }
    }
    private suspend fun fixture(): Long {
        val plan = plans.createPlan("Plano original"); plans.setActivePlan(plan)
        val workout = plans.addWorkout(plan, "Misto")
        val weight = (exercises.createCustom(ExerciseDraft("Halter teste")) as SaveExerciseResult.Saved).exerciseId
        val time = (exercises.createCustom(ExerciseDraft("Prancha teste", trackingType = TrackingType.TIME)) as SaveExerciseResult.Saved).exerciseId
        plans.addExerciseToWorkout(workout, weight, ExerciseTarget.Repetitions(2, 0, 10, Duration.ofSeconds(37)))
        plans.addExerciseToWorkout(workout, time, ExerciseTarget.Timed(2, 45, Duration.ofSeconds(60)))
        sessions.startSession(workout)
        val draft = sessions.observeDraft().first()!!
        sessions.saveSetAndSetCompleted(draft.exercises[0].sets[0].id, SetValues(0.0, 0), true)
        sessions.saveSetAndSetCompleted(draft.exercises[1].sets[0].id, SetValues(durationSeconds = 45), true)
        sessions.setExerciseNote(draft.exercises[0].id, "Falhei na 1ª e reduzi a carga")
        sessions.finishSession(draft.id)
        sessions.startSession(workout)
        val next = sessions.observeDraft().first()!!
        sessions.addSet(next.exercises[0].id)
        sessions.saveSetAndSetCompleted(next.exercises[0].sets[0].id, SetValues(22.5, null), true)
        preferences.setThemeMode(ThemeMode.DARK); preferences.setPrefillEnabled(false)
        return plan
    }
    private suspend fun exported(mode: BackupMode): String {
        val t = token(); engine.export(t, mode).copyTo(engine.file(t, "import"), overwrite = true); return t
    }
    private suspend fun summary(t: String) = engine.validate(engine.file(t, "import"), t)
    @Test fun fullReplacesOccupiedInstallationAndPreservesMixedDraftHistoryPreferencesAndExtras() = runBlocking {
        val original = fixture()
        val before = sessions.observeDraft().first()!!
        val t = exported(BackupMode.FULL)
        assertTrue(summary(t).hasDraft); assertEquals(1L, summary(t).sessions)
        plans.renamePlan(original, "Alterado"); preferences.setThemeMode(ThemeMode.LIGHT)
        assertTrue(engine.restore(t))
        assertEquals(before, sessions.observeDraft().first())
        val history = sessions.getExerciseHistoryPage(before.exercises[0].exerciseId!!, TrackingType.WEIGHT_REPS, null)
        assertEquals(1, history.entries.size)
        assertEquals(0.0, history.entries.single().occurrences.single().sets.single().weightKg!!, 0.0)
        assertEquals("Falhei na 1ª e reduzi a carga", history.entries.single().occurrences.single().note) // 0.6.1: v5
        assertEquals(ThemeMode.DARK, preferences.snapshot().settings.themeMode)
        assertFalse(preferences.snapshot().settings.prefillEnabled)
        assertEquals(1, sessions.observeHistory().first().size)
        assertTrue(db.planDao().observePlans().first().any { it.name == "Plano original" })
    }
    /** S15: backup v2 (sem `is_partial`) restaura com treinos completos; v3 preserva a marcação parcial. */
    @Test fun v2BackupRestoresWithDefaultsAndV3PreservesPartialFlag() = runBlocking {
        fixture()
        val completed = sessions.observeHistory().first().single()
        assertTrue(sessions.setSessionPartial(completed.id, true))
        val current = exported(BackupMode.FULL)
        assertTrue(engine.restore(current))
        assertTrue(sessions.observeHistory().first().single().isPartial)
        val t = exported(BackupMode.FULL)
        val file = engine.file(t, "import")
        val lines = file.readText().trimEnd('\n').split('\n').map { line ->
            val obj = BackupFormat.json.parseToJsonElement(line).jsonObject
            if (obj.getValue("recordType").jsonPrimitive.content != "sessions") line
            else JsonObject(obj + ("data" to JsonObject(obj.getValue("data").jsonObject - "is_partial"))).toString()
        }
        val body = lines.dropLast(1).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
        val end = BackupFormat.json.parseToJsonElement(lines.last()).jsonObject
        val footer = JsonObject(end + ("data" to JsonObject(end.getValue("data").jsonObject + ("sha256" to JsonPrimitive(BackupFormat.sha(body))))))
        file.writeBytes(rewriteBackupHeader(body + (footer.toString() + "\n").toByteArray(Charsets.UTF_8)) {
            JsonObject(it + ("version" to JsonPrimitive(2)))
        })
        assertEquals(1L, summary(t).sessions)
        assertTrue(engine.restore(t))
        assertFalse(sessions.observeHistory().first().single().isPartial)
        assertNotNull(sessions.observeDraft().first())
    }
    /**
     * S16: backup v3 de catálogo v1 (sem colunas novas e sem os nativos de tempo) restaura; a sincronização
     * marca os nativos unilaterais. UX-FB-30: os nativos posteriores não são gravados, só oferecidos na escolha.
     */
    @Test fun v3BackupWithLegacyCatalogRestoresAndAlignsItsNatives() = runBlocking {
        fixture()
        // Com observação, todos os nativos do arquivo continuam gravados depois da conversão.
        db.openHelper.writableDatabase.execSQL("UPDATE exercises SET user_note = 'n' WHERE is_custom = 0")
        val t = exported(BackupMode.FULL)
        val file = engine.file(t, "import")
        val v4Columns = BackupColumns.all.values.flatten().filter { it.since == 4 }.map { it.name }.toSet()
        val newNatives = com.loggym.data.seed.NativeExercises.available.filter { it.catalogVersion in 2..7 }.map { it.key }.toSet()
        val lines = file.readText().trimEnd('\n').split('\n').mapNotNull { line ->
            val obj = BackupFormat.json.parseToJsonElement(line).jsonObject
            val type = obj.getValue("recordType").jsonPrimitive.content
            if (type == "header" || type == "end") return@mapNotNull line
            val data = obj.getValue("data").jsonObject
            if (type == "exercises" && data["native_key"]?.let { it != JsonNull && it.jsonPrimitive.content in newNatives } == true) return@mapNotNull null
            JsonObject(obj + ("data" to JsonObject(data - v4Columns))).toString()
        }
        val body = lines.dropLast(1).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
        val end = BackupFormat.json.parseToJsonElement(lines.last()).jsonObject
        val counts = end.getValue("data").jsonObject.getValue("counts").jsonObject
        val fixedCounts = JsonObject(counts + ("exercises" to JsonPrimitive(counts.getValue("exercises").jsonPrimitive.long - newNatives.size)))
        val footer = JsonObject(end + ("data" to JsonObject(end.getValue("data").jsonObject + ("counts" to fixedCounts) + ("sha256" to JsonPrimitive(BackupFormat.sha(body))))))
        file.writeBytes(rewriteBackupHeader(body + (footer.toString() + "\n").toByteArray(Charsets.UTF_8)) {
            JsonObject(it + ("version" to JsonPrimitive(3)) + ("catalog" to JsonPrimitive(BackupFormat.catalogHash(1))))
        })
        summary(t)
        assertTrue(engine.restore(t))
        val natives = db.openHelper.readableDatabase.query("SELECT native_key, is_unilateral, tracking_type FROM exercises WHERE is_custom = 0").use { c ->
            buildMap { while (c.moveToNext()) put(c.getString(0), c.getInt(1) to c.getString(2)) }
        }
        val published = com.loggym.data.seed.NativeExercises.all.filter { it.catalogVersion == 1 }
        assertEquals(published.map { it.key }.toSet(), natives.keys)
        published.forEach { native ->
            assertEquals(native.key, (if (native.isUnilateral) 1 else 0) to native.trackingType.key, natives[native.key])
        }
        assertNotNull(sessions.observeDraft().first())
        // E o backup seguinte, já no catálogo vigente, continua válido.
        summary(exported(BackupMode.FULL))
        Unit
    }
    /** Backup v5 (sem as variações) restaura; o equipamento dos nativos volta pelo catálogo e o v6 preserva tudo. */
    @Test fun v5BackupRestoresWithDefaultsAndV6KeepsVariations() = runBlocking {
        fixture()
        db.openHelper.writableDatabase.execSQL("UPDATE exercises SET user_note = 'n' WHERE is_custom = 0")
        val id = (exercises.createCustom(ExerciseDraft("Rosca variada", MuscleParticipations.of(MuscleGroup.BICEPS, MuscleGroup.FOREARMS, primary = MuscleGroup.FOREARMS),
            equipment = Equipment.DUMBBELLS, isAlternating = true)) as SaveExerciseResult.Saved).exerciseId
        exercises.updatePrefillOverride(id, false)
        suspend fun stored() = db.exerciseDao().getById(id)!!
        val before = stored()
        assertTrue(engine.restore(exported(BackupMode.FULL)))
        assertEquals(before, stored())

        val t = exported(BackupMode.FULL)
        val file = engine.file(t, "import")
        val v6Columns = BackupColumns.all.values.flatten().filter { it.since == 6 }.map { it.name }.toSet()
        assertEquals(setOf("equipment", "is_alternating", "primary_group", "prefill_override", "side_rest_seconds",
            "set_timer_switch_seconds", "rest_between_sides"), v6Columns)
        val lines = file.readText().trimEnd('\n').split('\n').map { line ->
            val obj = BackupFormat.json.parseToJsonElement(line).jsonObject
            if (obj.getValue("recordType").jsonPrimitive.content in setOf("header", "end")) line
            else JsonObject(obj + ("data" to JsonObject(obj.getValue("data").jsonObject - v6Columns))).toString()
        }
        val body = lines.dropLast(1).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
        val end = BackupFormat.json.parseToJsonElement(lines.last()).jsonObject
        val footer = JsonObject(end + ("data" to JsonObject(end.getValue("data").jsonObject + ("sha256" to JsonPrimitive(BackupFormat.sha(body))))))
        file.writeBytes(rewriteBackupHeader(body + (footer.toString() + "\n").toByteArray(Charsets.UTF_8)) {
            JsonObject(it + ("version" to JsonPrimitive(5)))
        })
        assertTrue(engine.restore(t))
        // Sem principal no arquivo, vale o que o app antigo exibia: o primeiro grupo na ordem fixa.
        val muscles = MuscleParticipations.of(MuscleGroup.BICEPS, MuscleGroup.FOREARMS)
        assertEquals(before.copy(equipment = null, isAlternating = false, muscleGroups = muscles.factors, primaryGroup = MuscleGroup.BICEPS,
            prefillOverride = null, baseKey = com.loggym.domain.model.CustomExerciseBaseKey.ofExercise(id)), stored())
        assertEquals(Equipment.DUMBBELLS, db.exerciseDao().getAll().single { it.nativeKey == "supino_reto_halteres" }.equipment)
    }

    /** RF-220: backup da 0.8.0 (v8, catálogo v3) traz o crossover como "polia"; ao importar, o histórico conta as duas polias. */
    @Test fun v8BackupCorrectsPairedCablesVolumeAndKeepsRecordedValues() = runBlocking {
        // A v8 só representa cores da paleta antiga.
        plans.observePlan(fixture()).first()!!.workouts.forEach { plans.setWorkoutColor(it.id, com.loggym.domain.model.LegacyWorkoutColors.light[2]) }
        val sql = db.openHelper.writableDatabase
        val crossover = db.exerciseDao().getAll().single { it.nativeKey == "crossover" }.id
        val custom = (exercises.createCustom(ExerciseDraft("Minha polia", equipment = Equipment.CABLE)) as SaveExerciseResult.Saved).exerciseId
        val done = sessions.observeHistory().first().single()
        val item = sessions.observeSession(done.id).first()!!.exercises.first()
        sql.execSQL("DELETE FROM session_sets WHERE session_exercise_id IN (SELECT id FROM session_exercises WHERE session_id = ${done.id})")
        sql.execSQL("DELETE FROM session_exercises WHERE session_id = ${done.id} AND id <> ${item.id}")
        sql.execSQL("""UPDATE session_exercises SET exercise_id = $crossover, exercise_name = 'Crossover na polia', tracking_type = 'WEIGHT_REPS',
            is_unilateral = 0, is_alternating = 0, equipment = 'cable', rep_min = 8, rep_max = 12, target_duration_seconds = NULL WHERE id = ${item.id}""")
        sql.execSQL("INSERT INTO session_sets (id,session_exercise_id,position,weight_kg,reps,is_completed,sides_split) VALUES (9001,${item.id},0,25,10,1,0)")
        sql.execSQL("UPDATE exercises SET equipment = 'cable' WHERE equipment = 'cables'")
        val before = sessions.observeSession(done.id).first()!!
        assertEquals(250.0, sessions.observeHistory().first().single().volumeKg!!, 0.0)
        val t = exported(BackupMode.FULL)
        engine.file(t, "import").let { f -> f.writeBytes(rewriteBackupHeader(f.readBytes()) {
            JsonObject(it + ("version" to JsonPrimitive(8)) + ("catalog" to JsonPrimitive(BackupFormat.catalogHash(3)))) }) }
        assertTrue(engine.restore(t))

        assertEquals(500.0, sessions.observeHistory().first().single().volumeKg!!, 0.0)
        val after = sessions.observeSession(done.id).first()!!
        assertEquals(before.withoutPlannedData().exercises.map { it.copy(equipment = Equipment.CABLES) }, after.exercises)
        assertEquals(before.copy(exercises = emptyList()), after.copy(exercises = emptyList()))
        // Personalizado: a escolha é da pessoa.
        assertEquals(Equipment.CABLE, db.exerciseDao().getById(custom)!!.equipment)
        // E o backup novo leva "duas polias" de ida e volta.
        val again = exported(BackupMode.FULL)
        assertTrue(engine.file(again, "import").readText().contains("\"equipment\":\"cables\""))
        assertTrue(engine.restore(again))
        assertEquals(after, sessions.observeSession(done.id).first()!!)
    }

    /** S18: treino parado entre os lados volta igual; arquivo v6, sem as colunas novas, vira série pendente sem perder valores. */
    @Test fun halfConfirmedDraftSurvivesBackupAndV6FilesStillRestore() = runBlocking {
        fixture()
        val id = (exercises.createCustom(ExerciseDraft("Serrote", isUnilateral = true)) as SaveExerciseResult.Saved).exerciseId
        val added = sessions.addExerciseToSession(sessions.observeDraft().first()!!.id, id,
            ExerciseTarget.Repetitions(2, 8, 12, java.time.Duration.ofSeconds(90), sideRestSeconds = 120))!!
        suspend fun draft() = sessions.observeDraft().first()!!
        val set = draft().exercises.single { it.id == added }.sets[0].id
        assertTrue(sessions.confirmSide(set, SetSide.LEFT, com.loggym.domain.logic.SideValues(15.0, 10)))
        val before = draft()
        assertTrue(before.restBetweenSides)
        assertTrue(engine.restore(exported(BackupMode.FULL)))
        // Restaurar encerra cronômetros; confirmação e valores continuam.
        assertEquals(before.exercises, draft().exercises)
        assertEquals(SetSide.LEFT, draft().exercises.flatMap { it.sets }.single { it.id == set }.confirmedSide)

        val t = exported(BackupMode.FULL)
        val file = engine.file(t, "import")
        val newColumns = BackupColumns.all.values.flatten().filter { it.since == 7 }.map { it.name }.toSet()
        assertEquals(setOf("confirmed_side", "rest_set_id", "set_timer_side"), newColumns)
        val lines = file.readText().trimEnd('\n').split('\n').map { line ->
            val obj = BackupFormat.json.parseToJsonElement(line).jsonObject
            if (obj.getValue("recordType").jsonPrimitive.content in setOf("header", "end")) line
            else JsonObject(obj + ("data" to JsonObject(obj.getValue("data").jsonObject - newColumns))).toString()
        }
        val body = lines.dropLast(1).joinToString("\n", postfix = "\n").toByteArray(Charsets.UTF_8)
        val end = BackupFormat.json.parseToJsonElement(lines.last()).jsonObject
        val footer = JsonObject(end + ("data" to JsonObject(end.getValue("data").jsonObject + ("sha256" to JsonPrimitive(BackupFormat.sha(body))))))
        file.writeBytes(rewriteBackupHeader(body + (footer.toString() + "\n").toByteArray(Charsets.UTF_8)) {
            JsonObject(it + ("version" to JsonPrimitive(6)))
        })
        assertTrue(engine.restore(t))
        val restored = draft().exercises.flatMap { it.sets }.single { it.id == set }
        assertNull(restored.confirmedSide); assertFalse(restored.isCompleted)
        assertEquals(15.0 to 10, restored.weightKg to restored.reps)
    }

    /**
     * S21: grupos (com arquivado), fatores, nativo alterado e snapshots vão e voltam, também depois de uma reversão, e a
     * sincronização do catálogo que roda após restaurar não desfaz a edição.
     */
    @Test fun v10KeepsGroupsFactorsAndEditedNativesThroughRestoreAndRollback() = runBlocking {
        fixture()
        val groups = MuscleGroupRepositoryImpl(db, com.loggym.nativeGroupNames, coordinator)
        val lombar = (groups.create("Core") as SaveMuscleGroupResult.Saved).id
        val pulldown = db.exerciseDao().getAll().single { it.nativeKey == "puxada_frontal" }
        val muscles = MuscleParticipations(mapOf(MuscleGroup.BACK to 100, MuscleGroup.BICEPS to 35, lombar to 0), MuscleGroup.BACK)
        exercises.update(pulldown.id, ExerciseDraft("Puxada do meu jeito", muscles, null, equipment = pulldown.equipment))
        val gone = (exercises.createCustom(ExerciseDraft("Vai sumir", MuscleParticipations.of(lombar))) as SaveExerciseResult.Saved).exerciseId
        val draft = sessions.observeDraft().first()!!
        sessions.addExerciseToSession(draft.id, gone, InputRules.DEFAULT_TARGET); exercises.deleteCustom(gone)
        groups.setArchived(lombar, true)
        suspend fun state() = listOf(db.exerciseDao().getAll(), groups.observeCustom().first(), sessions.observeDraft().first()!!.exercises)
        val before = state()
        assertEquals(setOf(NativeField.NAME, NativeField.DESCRIPTION, NativeField.MUSCLES, NativeField.CLASSIFICATION),
            db.exerciseDao().getById(pulldown.id)!!.overrides)
        val full = exported(BackupMode.FULL); val interrupted = exported(BackupMode.FULL)

        exercises.restoreNative(pulldown.id); groups.update(lombar, "Outro nome", null); groups.setArchived(lombar, false)
        val changed = state(); assertNotEquals(before, changed)
        engine.checkpoint = { if (it == "preferences_applied") throw IOException("simulada") }
        assertFalse(engine.restore(interrupted)); assertEquals(changed, state())
        engine.checkpoint = {}
        assertTrue(engine.restore(full)); assertEquals(before, state())
        restart(); NativeCatalogSync.sync(db.openHelper.writableDatabase)
        assertEquals(before[0], db.exerciseDao().getAll())

        // Sem histórico, o cadastro é o mesmo e nenhum treino entra.
        assertTrue(engine.restore(exported(BackupMode.WITHOUT_HISTORY)))
        assertEquals(before[0], db.exerciseDao().getAll())
        assertNull(sessions.observeDraft().first())
        assertEquals(listOf(lombar.key), db.muscleGroupDao().getAll().map { it.key })
    }

    /** UX-FB-35: o planejado, os vínculos e as horas voltam iguais; um arquivo v11 abre sem o dado, e não com zero. */
    @Test fun v12KeepsThePlannedWorkoutAndV11OpensWithoutIt() = runBlocking {
        fixture()
        val ids = listOf(sessions.observeHistory().first().single().id, sessions.observeDraft().first()!!.id)
        suspend fun state() = ids.map { sessions.observeSession(it).first() ?: sessions.observeDraft().first() to sessions.getPlannedExercises(it) }
        val before = state()
        assertEquals(listOf(2, 2), ids.map { sessions.getPlannedExercises(it).size })
        assertEquals(clock.instant(), sessions.observeSession(ids[0]).first()!!.exercises[0].sets[0].completedAt)
        val t = exported(BackupMode.FULL)
        val old = rewriteBackupHeader(engine.file(t, "import").readBytes()) { JsonObject(it + ("version" to JsonPrimitive(11))) }
        assertTrue(engine.restore(t))
        assertEquals(before, state())

        val legacy = token(); engine.file(legacy, "import").writeBytes(old)
        assertTrue(engine.restore(legacy))
        assertEquals(listOf(0, 0), ids.map { sessions.getPlannedExercises(it).size })
        val opened = sessions.observeSession(ids[0]).first()!!
        assertTrue(opened.exercises.all { e -> e.plannedId == null && e.sets.all { it.isCompleted && it.completedAt == null } })
    }

    /** UX-FB-40: as versões voltam iguais; sem elas no arquivo, o registro começa com o plano dele, na data em que foi gravado. */
    @Test fun v13KeepsPlanVersionsAndOlderOrLightFilesStartFromTheActivePlan() = runBlocking {
        val plan = fixture()
        suspend fun versions() = plans.observePlanVersions().first()
        val item = plans.observePlan(plan).first()!!.workouts.single().exercises.first()
        plans.updateWorkoutExercise(item.id, ExerciseTarget.Repetitions(5, 0, 10, Duration.ofSeconds(37)))
        preferences.setWorkoutOrder(WorkoutOrder.NAME)
        val before = versions(); assertEquals(listOf(4, 7), before.map { it.totalSets }.sorted())
        val full = exported(BackupMode.FULL); val again = exported(BackupMode.FULL); val undone = token(); val light = exported(BackupMode.WITHOUT_HISTORY); val v12 = exported(BackupMode.FULL)
        engine.file(v12, "import").let { f -> f.writeBytes(rewriteBackupHeader(f.readBytes()) { JsonObject(it + ("version" to JsonPrimitive(12))) }) }
        engine.file(v12, "import").copyTo(engine.file(undone, "import"))
        plans.deletePlan(plan)
        assertTrue(engine.restore(full)); assertEquals(before, versions())
        for (t in listOf(light, v12)) {
            assertTrue(engine.restore(t))
            val only = versions().single()
            assertEquals(listOf("Plano original", 7, clock.instant(), null), listOf(only.planName, only.totalSets, only.startedAt, only.endedAt))
        }
        assertEquals("ausente no arquivo antigo", WorkoutOrder.PLAN, preferences.snapshot().settings.workoutOrder)
        // A reversão repõe exatamente as versões e a preferência anteriores.
        assertTrue(engine.restore(again)); engine.checkpoint = { if (it == "preferences_applied") throw IOException("simulada") }
        assertFalse(engine.restore(undone)); assertEquals(before, versions())
        assertEquals(WorkoutOrder.NAME, preferences.snapshot().settings.workoutOrder)
    }

    /** UX-FB-42: um arquivo do catálogo v7 ainda traz Prancha e Rotação de tronco como pais e dá o mesmo cadastro de hoje. */
    @Test fun olderCatalogWithSeparateAbsBasesOpensInTheSingleOne() = runBlocking {
        fixture()
        listOf("prancha_lateral", "rotacao_de_tronco_na_maquina", "abdominal_polia", "corrida_na_esteira").forEach { key ->
            db.withTransaction { com.loggym.data.repository.VariationStore(db).native(key, inLibrary = true) }
        }
        exercises.createCustom(ExerciseDraft("Abdominal com toalha", MuscleParticipations.of(MuscleGroup.ABS), baseKey = "abdominal", type = VariationType(null, "Toalha")))
        val before = db.exerciseDao().getAll()
        val old = exported(BackupMode.FULL)
        engine.file(old, "import").let { f -> f.writeBytes(rewriteBackupHeader(f.readBytes()) { JsonObject(it + ("version" to JsonPrimitive(15)) + ("catalog" to JsonPrimitive(BackupFormat.catalogHash(7)))) }) }
        val text = engine.file(old, "import").readText()
        listOf("base_key" to "prancha", "base_key" to "rotacao_de_tronco", "variation_key" to "na_polia", "base_key" to "esteira").forEach { (column, value) ->
            assertTrue(value, "\"$column\":\"$value\"" in text) }
        assertTrue(engine.restore(old)); assertEquals(before, db.exerciseDao().getAll())
        summary(exported(BackupMode.FULL)); Unit
    }

    /** UX-FB-50: um arquivo do catálogo v9 ou v10 confere pela participação daquela época e entra com a revista. */
    @Test fun catalogV9FileReceivesTheReviewedMuscles() = olderCatalogReceivesTheReviewedMuscles(9)
    @Test fun catalogV10FileReceivesTheReviewedMuscles() = olderCatalogReceivesTheReviewedMuscles(10)
    @Test fun catalogV11FileReceivesTheSplitMuscles() = olderCatalogReceivesTheReviewedMuscles(11, "rosca_martelo_com_corda_na_polia")

    /** UX-FB-58: "afastados" de um arquivo da 1.1.0 volta como abertura, e baixos com afastados cabem na mesma variação. */
    @Test fun feetPositionAndStanceSurviveTheBackup() = runBlocking {
        fixture()
        val type = NativeExercises.byKey.getValue("leg_press").catalog.type
        suspend fun press(name: String, vararg traits: VariationTrait) = (exercises.createCustom(ExerciseDraft(name, MuscleParticipations.of(MuscleGroup.QUADS),
            equipment = Equipment.MACHINE_PLATES, baseKey = "leg_press", type = type, traits = VariationTraits.of(*traits))) as SaveExerciseResult.Saved).exerciseId
        val wide = press("Leg afastado", VariationTrait.FEET_APART)
        val old = exported(BackupMode.FULL)
        engine.file(old, "import").let { f -> f.writeBytes(rewriteBackupHeader(f.readBytes()) { JsonObject(it + ("catalog" to JsonPrimitive(BackupFormat.catalogHash(11)))) }) }
        assertTrue("\"traits\":\"feet=wide\"" in engine.file(old, "import").readText())
        val both = press("Leg baixo e afastado", VariationTrait.FEET_LOW, VariationTrait.FEET_APART)
        val new = exported(BackupMode.FULL)
        assertTrue(engine.restore(old))
        assertEquals(VariationTrait.FEET_APART, db.exerciseDao().getById(wide)!!.toDomain().traits[TraitKind.STANCE]); assertNull(db.exerciseDao().getById(both))
        assertTrue(engine.restore(new))
        assertEquals(VariationTraits.of(VariationTrait.FEET_LOW, VariationTrait.FEET_APART), db.exerciseDao().getById(both)!!.toDomain().traits)
    }

    /** UX-FB-59: um arquivo do catálogo v11 traz a remada de um braço com triângulo e o apoio como posição; entra sem perder nada. */
    @Test fun bodySupportElbowAndHandleSurviveTheBackup() = runBlocking {
        fixture()
        val type = NativeExercises.byKey.getValue("remada_baixa").catalog.type
        suspend fun row(name: String, vararg traits: VariationTrait) = (exercises.createCustom(ExerciseDraft(name, MuscleParticipations.of(MuscleGroup.LATS),
            equipment = Equipment.CABLE, isUnilateral = true, baseKey = "remada", type = type, traits = VariationTraits.of(*traits))) as SaveExerciseResult.Saved).exerciseId
        val native = db.withTransaction { com.loggym.data.repository.VariationStore(db).native("remada_baixa_unilateral_na_polia", inLibrary = true) }.id
        val supported = row("Remada apoiada", VariationTrait.CHEST_SUPPORTED)
        val before = db.exerciseDao().getAll(); val old = exported(BackupMode.FULL)
        engine.file(old, "import").let { f -> f.writeBytes(rewriteBackupHeader(f.readBytes()) { JsonObject(it + ("catalog" to JsonPrimitive(BackupFormat.catalogHash(11)))) }) }
        engine.file(old, "import").readText().let { assertTrue("\"traits\":\"handle=triangle\"" in it); assertTrue("\"traits\":\"position=chest_supported\"" in it) }
        val all = arrayOf(VariationTrait.NEUTRAL, VariationTrait.SINGLE_HANDLE, VariationTrait.ELBOW_TUCKED, VariationTrait.SEATED, VariationTrait.INCLINED, VariationTrait.CHEST_SUPPORTED)
        val complete = row("Remada completa", *all); val new = exported(BackupMode.FULL)
        assertTrue(engine.restore(old)); assertEquals(before, db.exerciseDao().getAll())
        assertTrue(db.exerciseDao().getById(native)!!.traits.isEmpty)
        assertEquals(VariationTrait.CHEST_SUPPORTED, db.exerciseDao().getById(supported)!!.toDomain().traits[TraitKind.SUPPORT])
        assertTrue(engine.restore(new)); assertEquals(VariationTraits.of(*all), db.exerciseDao().getById(complete)!!.toDomain().traits)
    }

    private fun olderCatalogReceivesTheReviewedMuscles(version: Int, key: String = "levantamento_terra") = runBlocking {
        fixture()
        val native = NativeExercises.byKey.getValue(key); val old = native.asOf(version).muscles
        val id = db.withTransaction { com.loggym.data.repository.VariationStore(db).native(native.key, inLibrary = true) }.id
        val before = db.exerciseDao().getAll()
        val encoded = { muscles: MuscleParticipations -> com.loggym.data.local.Converters.encodeFactors(muscles.factors) }
        assertNotEquals(encoded(old), encoded(native.muscles))
        val legacy = exported(BackupMode.FULL)
        engine.file(legacy, "import").let { f -> f.writeBytes(rewriteBackupHeader(f.readBytes()) { JsonObject(it + ("catalog" to JsonPrimitive(BackupFormat.catalogHash(version)))) }) }
        assertTrue("\"muscle_groups\":\"${encoded(old)}\"" in engine.file(legacy, "import").readText())
        exercises.setInLibrary(id, false)
        assertTrue(engine.restore(legacy)); assertEquals(before, db.exerciseDao().getAll())
        Unit
    }

    /** UX-FB-30: v14 leva pais, tipos e o que está salvo; um v13 dá o mesmo cadastro, com pais próprios para os personalizados. */
    @Test fun v14KeepsBasesAndVariationsAndV13IsConverted() = runBlocking {
        fixture()
        val muscles = MuscleParticipations.of(MuscleGroup.BICEPS)
        val own = (exercises.createCustom(ExerciseDraft("Rosca da casa", muscles, newBaseName = "Meu pai", type = VariationType(null, "Em pé"))) as SaveExerciseResult.Saved).exerciseId
        val variation = (exercises.createCustom(ExerciseDraft("Rosca com toalha", muscles, baseKey = "rosca_de_biceps", type = VariationType(null, "Toalha"))) as SaveExerciseResult.Saved).exerciseId
        val draft = sessions.observeDraft().first()!!
        sessions.addExerciseToSession(draft.id, ExerciseChoice.New(VariationDraft("rosca_de_biceps", VariationType("martelo", "Martelo"), Equipment.KETTLEBELL, muscles = muscles)), InputRules.DEFAULT_TARGET)
        val ownBase = db.exerciseDao().getById(own)!!.baseKey
        exercises.updateBaseNote(ownBase, "do meu"); exercises.updateBaseNote("rosca_de_biceps", "do catálogo")
        exercises.createCustom(ExerciseDraft("Rosca articulada", muscles, equipment = Equipment.MACHINE_PLATES_INDEPENDENT, baseKey = "rosca_de_biceps", type = VariationType(null, "Articulada")))
        suspend fun state() = listOf(db.exerciseDao().getAll(), db.exerciseDao().getCustomBases(), sessions.observeDraft().first(), db.exerciseDao().observeBaseNotes().first())
        val before = state()
        val full = exported(BackupMode.FULL); val interrupted = exported(BackupMode.FULL); val v13 = exported(BackupMode.FULL); val v14 = exported(BackupMode.FULL)
        engine.file(v14, "import").let { f -> f.writeBytes(rewriteBackupHeader(f.readBytes()) { JsonObject(it + ("version" to JsonPrimitive(14)) + ("catalog" to JsonPrimitive(BackupFormat.catalogHash(6)))) }) }
        engine.file(v13, "import").let { f -> f.writeBytes(rewriteBackupHeader(f.readBytes()) { JsonObject(it + ("version" to JsonPrimitive(13)) + ("catalog" to JsonPrimitive(BackupFormat.catalogHash(5)))) }) }
        exercises.updateBaseNote("rosca_de_biceps", null); exercises.deleteCustom(own); exercises.setInLibrary(variation, false)
        val changed = state(); assertNotEquals(before, changed)
        engine.checkpoint = { if (it == "preferences_applied") throw IOException("simulada") }
        assertFalse(engine.restore(interrupted)); assertEquals(changed, state())
        engine.checkpoint = {}
        assertTrue(engine.restore(full)); assertEquals(before, state())

        // Um arquivo v14 é igual, sem as observações dos pais, e recebe a classificação por subgrupo dos nativos.
        assertTrue(engine.restore(v14)); assertEquals(before.dropLast(1) + listOf(emptyList<Any>()), state())

        assertTrue(engine.restore(v13))
        val rows = db.exerciseDao().getAll()
        assertEquals(before[2], sessions.observeDraft().first())
        val customs = rows.filter { it.isCustom }
        assertTrue(customs.size >= 3 && customs.all { it.inLibrary && it.baseKey == com.loggym.domain.model.CustomExerciseBaseKey.ofExercise(it.id) })
        assertEquals(customs.map { it.baseKey }.toSet(), db.exerciseDao().getCustomBases().map { it.key }.toSet())
        summary(exported(BackupMode.FULL)); Unit
    }

    /**
     * UX-FB-48: v16 leva as características, com e sem histórico, e desfaz uma restauração interrompida. Um v15, em que a pegada
     * vinha no tipo, dá o mesmo cadastro, com o histórico em cada variação.
     */
    @Test fun v16KeepsTraitsAndV15TypesBecomeTypeAndTraits() = runBlocking {
        fixture()
        val muscles = MuscleParticipations.of(MuscleGroup.BACK)
        fun row(type: String, equipment: Equipment, vararg traits: VariationTrait) = ExerciseChoice.New(VariationDraft("remada", VariationType(type, null), equipment,
            muscles = muscles, traits = VariationTraits.of(*traits)), saveToLibrary = true)
        val draft = sessions.observeDraft().first()!!
        // O que um v15 também sabia dizer: um nativo, e uma variação da pessoa com um tipo que trazia a pegada.
        val native = db.withTransaction { com.loggym.data.repository.VariationStore(db).native("remada_baixa_supinada_na_polia", inLibrary = true) }
        assertEquals("grip=supinated", native.traits.encode())
        sessions.addExerciseToSession(draft.id, row("baixa", Equipment.MACHINE, VariationTrait.SUPINATED), InputRules.DEFAULT_TARGET)
        sessions.addExerciseToSession(draft.id, row("baixa", Equipment.MACHINE, VariationTrait.TRIANGLE), InputRules.DEFAULT_TARGET)
        suspend fun state() = listOf(db.exerciseDao().getAll(), db.exerciseDao().getCustomBases(), sessions.observeDraft().first(), sessions.observeHistory().first())
        val simple = state(); val v15 = exported(BackupMode.FULL); val v15Light = exported(BackupMode.WITHOUT_HISTORY)
        for (token in listOf(v15, v15Light)) engine.file(token, "import").let { f ->
            f.writeBytes(rewriteBackupHeader(f.readBytes()) { JsonObject(it + ("version" to JsonPrimitive(15)) + ("catalog" to JsonPrimitive(BackupFormat.catalogHash(8)))) })
            val text = f.readText(); assertFalse("\"traits\"" in text); assertEquals(2, text.split("\"variation_key\":\"baixa_supinada\"").size - 1)
        }

        // O que só a v16 diz: duas características, um nativo completado pela pessoa e nenhuma informada.
        sessions.addExerciseToSession(draft.id, row("cavalinho_com_apoio", Equipment.MACHINE, VariationTrait.WIDE, VariationTrait.SEMI_PRONATED), InputRules.DEFAULT_TARGET)
        sessions.addExerciseToSession(draft.id, row("cavalinho_com_apoio", Equipment.MACHINE_PLATES), InputRules.DEFAULT_TARGET)
        val chest = db.withTransaction { com.loggym.data.repository.VariationStore(db).native("remada_cavalinho_com_apoio_de_peito", inLibrary = true) }.toDomain()
        assertTrue(exercises.update(chest.id, ExerciseDraft(chest.name, chest.muscles, chest.description, equipment = chest.equipment, traits = VariationTraits.of(VariationTrait.PRONATED))) is SaveExerciseResult.Saved)
        val before = state()
        val full = exported(BackupMode.FULL); val light = exported(BackupMode.WITHOUT_HISTORY); val interrupted = exported(BackupMode.FULL)
        assertTrue("\"traits\":\"grip=semi_pronated,width=wide\"" in engine.file(full, "import").readText())
        exercises.restoreNative(chest.id); exercises.setInLibrary(native.id, false)
        val changed = state(); assertNotEquals(before, changed)
        engine.checkpoint = { if (it == "preferences_applied") throw IOException("simulada") }
        assertFalse(engine.restore(interrupted)); assertEquals("desfeita sem perder nada", changed, state())
        engine.checkpoint = {}
        assertTrue(engine.restore(full)); assertEquals(before, state())
        assertTrue(engine.restore(light)); assertEquals(before[0], db.exerciseDao().getAll())
        assertTrue(sessions.observeHistory().first().isEmpty())

        assertTrue(engine.restore(v15)); assertEquals(simple, state())
        assertTrue(engine.restore(v15Light)); assertEquals(simple[0], db.exerciseDao().getAll())
        summary(exported(BackupMode.FULL)); Unit
    }

    /** S21: arquivo v9 recebe fatores padrão pelo principal gravado, no cadastro e nos treinos. */
    @Test fun v9BackupReceivesDefaultFactors() = runBlocking {
        fixture()
        db.openHelper.writableDatabase.execSQL("UPDATE exercises SET user_note = 'n' WHERE is_custom = 0")
        val muscles = MuscleParticipations(mapOf(MuscleGroup.BICEPS to 20, MuscleGroup.FOREARMS to 90), MuscleGroup.FOREARMS)
        val id = (exercises.createCustom(ExerciseDraft("Rosca", muscles)) as SaveExerciseResult.Saved).exerciseId
        val draft = sessions.observeDraft().first()!!
        val item = sessions.addExerciseToSession(draft.id, id, InputRules.DEFAULT_TARGET)!!
        plans.observePlans().first().forEach { plan -> plans.observePlan(plan.id).first()!!.workouts.forEach { plans.setWorkoutColor(it.id, com.loggym.domain.model.LegacyWorkoutColors.light[2]) } }
        val t = exported(BackupMode.FULL)
        engine.file(t, "import").let { f -> f.writeBytes(rewriteBackupHeader(f.readBytes()) { JsonObject(it + ("version" to JsonPrimitive(9))) }) }
        assertFalse(engine.file(t, "import").readText().contains("overrides"))
        assertTrue(engine.restore(t))
        assertEquals(MuscleParticipations.of(MuscleGroup.BICEPS, MuscleGroup.FOREARMS, primary = MuscleGroup.FOREARMS), db.exerciseDao().getById(id)!!.muscles)
        // O treino antigo não guardava o principal: vale o primeiro na ordem fixa, como a tela fazia.
        assertEquals(MuscleParticipations.of(MuscleGroup.BICEPS, MuscleGroup.FOREARMS),
            sessions.observeDraft().first()!!.exercises.single { it.id == item }.muscles)
        val natives = db.exerciseDao().getAll().filter { !it.isCustom }
        natives.forEach { assertEquals(com.loggym.data.seed.NativeExercises.byKey.getValue(it.nativeKey!!).muscles, it.muscles) }
        assertTrue(natives.isNotEmpty())
    }

    /** Exercício que deixou de ser unilateral mantém séries divididas: o backup precisa continuar exportável. */
    @Test fun splitSetsOfAFormerUnilateralExerciseStillExport() = runBlocking {
        fixture()
        val id = (exercises.createCustom(ExerciseDraft("Remada serrote", isUnilateral = true)) as SaveExerciseResult.Saved).exerciseId
        val draft = sessions.observeDraft().first()!!
        val added = sessions.addExerciseToSession(draft.id, id, InputRules.DEFAULT_TARGET)!!
        val set = sessions.observeDraft().first()!!.exercises.single { it.id == added }.sets.first()
        sessions.saveSetAndSetCompleted(set.id, SetValues(20.0, 10, sidesSplit = true, weightKgRight = 18.0, repsRight = 8), true)
        exercises.update(id, ExerciseDraft("Remada serrote"))
        assertTrue(engine.restore(exported(BackupMode.FULL)))
        val restored = sessions.observeDraft().first()!!.exercises.single { it.exerciseId == id }.sets.first()
        assertEquals(18.0, restored.weightKgRight!!, 0.0)
    }

    /** S19: o som do descanso volta pelo v8; arquivo v7 não informa e mantém o do aparelho; a reversão repõe o anterior. */
    @Test fun restSoundSurvivesRestoreRollbackAndLegacyFiles() = runBlocking {
        fixture()
        suspend fun sound() = preferences.snapshot().settings.restSoundEnabled
        preferences.setRestSoundEnabled(false)
        val v8 = exported(BackupMode.FULL); val v7 = exported(BackupMode.FULL)
        engine.file(v7, "import").let { f -> f.writeBytes(rewriteBackupHeader(f.readBytes()) { JsonObject(it + ("version" to JsonPrimitive(7))) }) }
        preferences.setRestSoundEnabled(true)
        assertTrue(engine.restore(v7)); assertTrue(sound())
        assertTrue(engine.restore(v8)); assertFalse(sound())

        val silent = exported(BackupMode.FULL)
        preferences.setRestSoundEnabled(true)
        engine.checkpoint = { if (it == "preferences_applied") throw IOException("simulada") }
        assertFalse(engine.restore(silent)); assertTrue(sound())
    }
    /** S19: com a tela aberta, uma segunda chamada (worker ou Activity recriada) não pode bloquear nem apagar arquivos em uso. */
    @Test fun recoveryRunsOncePerProcessWithoutDisturbingOpenScreens() = runBlocking {
        val phases = mutableListOf<PersistencePhase>()
        val watcher = launch(Dispatchers.Unconfined) { coordinator.phase.collect { phases += it } }
        val before = token(); engine.file(before, "export").writeText("órfão")
        listOf(async(Dispatchers.IO) { engine.recover() }, async(Dispatchers.IO) { engine.recover() }).awaitAll()
        assertFalse(engine.file(before, "export").exists())
        val inUse = token(); engine.file(inUse, "export").writeText("em uso")
        phases.clear(); engine.recover()
        assertTrue(engine.file(inUse, "export").exists())
        assertTrue(phases.none { it == PersistencePhase.RECOVERING })
        watcher.cancel()
    }
    @Test fun withoutHistoryRemovesDestinationDraftAndHistoryButKeepsPlansAndPreferences() = runBlocking {
        fixture(); val t = exported(BackupMode.WITHOUT_HISTORY)
        assertEquals(0L, summary(t).sessions); assertFalse(summary(t).hasDraft); assertEquals(0L, summary(t).sets)
        assertTrue(engine.restore(t)); assertNull(sessions.observeDraft().first()); assertTrue(sessions.observeHistory().first().isEmpty())
        assertEquals(ThemeMode.DARK, preferences.snapshot().settings.themeMode)
    }
    @Test fun bothModalitiesRestoreIntoCleanBusinessTables() = runBlocking {
        fixture()
        for (mode in BackupMode.entries) {
            val t = exported(mode)
            db.withTransaction { BackupData.clearBusiness(db.openHelper.writableDatabase) }
            assertTrue(engine.restore(t))
            assertEquals(mode == BackupMode.FULL, sessions.observeDraft().first() != null)
        }
    }
    @Test fun invalidFileNeverChangesExistingData() = runBlocking {
        fixture(); val before = sessions.observeDraft().first(); val settings = preferences.snapshot()
        val t = exported(BackupMode.FULL); engine.file(t, "import").appendText("{}\n")
        assertRejects<IllegalArgumentException>("Dados após o rodapé") { engine.restore(t) }
        assertEquals(before, sessions.observeDraft().first()); assertEquals(settings, preferences.snapshot())
    }
    @Test fun handledFailureAfterRoomAndAfterPreferencesRevertsBothStores() = runBlocking {
        fixture()
        for (point in listOf("undo_durable", "room_applied", "preferences_applied")) {
            val t = exported(BackupMode.FULL)
            preferences.setThemeMode(ThemeMode.LIGHT)
            val before = sessions.observeDraft().first(); val settings = preferences.snapshot()
            engine.checkpoint = { if (it == point) throw IOException("simulada") }
            assertFalse(engine.restore(t)); assertEquals(before, sessions.observeDraft().first()); assertEquals(settings, preferences.snapshot())
            assertEquals(PersistencePhase.READY, coordinator.phase.value)
            engine.checkpoint = {}
        }
    }
    private class ProcessDeath : Error()
    @Test fun processDeathAtEveryApplyBoundaryRecoversFromDurableJournal() = runBlocking {
        fixture()
        for (point in listOf("undo_durable", "room_applied", "preferences_applied", "committed")) {
            val t = exported(BackupMode.FULL)
            preferences.setThemeMode(ThemeMode.LIGHT)
            val before = preferences.snapshot()
            engine.checkpoint = { if (it == point) throw ProcessDeath() }
            assertTrue(runCatching { engine.restore(t) }.exceptionOrNull() is ProcessDeath)
            assertEquals(PersistencePhase.BLOCKED, coordinator.phase.value)
            restart()
            assertEquals(if (point == "committed") ThemeMode.DARK else before.settings.themeMode, preferences.snapshot().settings.themeMode)
            assertEquals(PersistencePhase.READY, coordinator.phase.value)
            engine.checkpoint = {}; preferences.setThemeMode(ThemeMode.DARK)
        }
    }
    @Test fun interruptedRollbackRepeatsAndCorruptUndoBlocksUntilRepaired() = runBlocking {
        fixture(); val t = exported(BackupMode.FULL)
        preferences.setThemeMode(ThemeMode.LIGHT)
        engine.checkpoint = { if (it == "preferences_applied") throw IOException(); if (it == "rollback_room") throw ProcessDeath() }
        assertRejects<ProcessDeath> { engine.restore(t) }
        val undo = engine.file(t, "undo"); val bytes = undo.readBytes(); undo.appendText("corrupt")
        val reopened = BackupEngine(context, db, preferences, coordinator, clock)
        assertRejects<IllegalStateException>("Cópia de recuperação indisponível") { reopened.recover() }; assertEquals(PersistencePhase.BLOCKED, coordinator.phase.value)
        undo.writeBytes(bytes); reopened.recover(); assertEquals(ThemeMode.LIGHT, preferences.snapshot().settings.themeMode)
    }
    @Test fun dataStoreFailureRevertsRoomAndInterruptedRollbackAfterPreferencesCanRetry() = runBlocking {
        fixture(); val t = exported(BackupMode.FULL)
        preferences.setThemeMode(ThemeMode.LIGHT)
        val before = sessions.observeDraft().first()
        val failing = object : UserPreferencesRepository by preferences {
            override suspend fun replace(snapshot: PersistedPreferences) {
                if (snapshot.settings.themeMode == ThemeMode.DARK) throw IOException("DataStore indisponível")
                preferences.replace(snapshot)
            }
        }
        val attempt = BackupEngine(context, db, failing, coordinator, clock)
        attempt.checkpoint = { if (it == "rollback_preferences") throw ProcessDeath() }
        assertRejects<ProcessDeath> { attempt.restore(t) }
        assertEquals(PersistencePhase.BLOCKED, coordinator.phase.value)
        restart()
        assertEquals(ThemeMode.LIGHT, preferences.snapshot().settings.themeMode)
        assertEquals(before, sessions.observeDraft().first())
    }
    @Test fun deletedIdentitiesWeakHistoryReferencesAndHigherDestinationAllocatorsSurvive() = runBlocking {
        val plan = fixture()
        val draft = sessions.observeDraft().first()!!
        val oldExercise = draft.exercises[0].exerciseId!!
        plans.deletePlan(plan); exercises.deleteCustom(oldExercise)
        val t = exported(BackupMode.FULL)
        db.withTransaction { db.openHelper.writableDatabase.execSQL("UPDATE sqlite_sequence SET seq=10000 WHERE name='exercises'") }
        assertTrue(engine.restore(t))
        assertEquals(draft, sessions.observeDraft().first())
        val next = exercises.createCustom(ExerciseDraft("Nova identidade")) as SaveExerciseResult.Saved
        assertTrue(next.exerciseId > 10000L)
        assertEquals(oldExercise, sessions.observeDraft().first()!!.exercises[0].exerciseId)
    }
    @Test fun checksumValidButSemanticallyInvalidFilesAreRejectedWithoutLiveMutation() = runBlocking {
        fixture(); val before = sessions.observeDraft().first()
        val t = exported(BackupMode.FULL)
        val rows = mutableListOf<BackupRow>()
        val header = engine.file(t, "import").inputStream().use { BackupFormat.read(it, header = {}, row = rows::add) }
        val changed = rows.map { row -> if (row.table != "session_sets") row else row.copy(values = kotlinx.serialization.json.JsonObject(row.values + ("reps" to kotlinx.serialization.json.JsonPrimitive(-1)))) }
        engine.file(t, "import").outputStream().use { BackupFormat.write(it, header, changed.asSequence()) }
        assertRejects<IllegalArgumentException>(FAILED_REQUIREMENT) { summary(t) }
        assertEquals(before, sessions.observeDraft().first())
    }
    @Test fun previousJournalCannotBeReportedAsSuccessfulNewImport() = runBlocking {
        fixture(); val t = exported(BackupMode.FULL)
        preferences.setThemeMode(ThemeMode.LIGHT)
        val old = token()
        db.withTransaction {
            db.openHelper.writableDatabase.execSQL("INSERT INTO restore_journal(id,operation_id,undo_sha256,phase,protocol_version) VALUES (1,?,'old','COMMITTED',1)", arrayOf(old))
        }
        assertRejects<IllegalStateException>("Conclua a recuperação anterior") { engine.restore(t) }
        assertEquals(ThemeMode.LIGHT, preferences.snapshot().settings.themeMode)
        engine.recover()
        assertEquals(PersistencePhase.READY, coordinator.phase.value)
    }
    @Test fun automaticCompletionInTheFileIsIgnoredOnRestore() = runBlocking {
        fixture()
        for (mode in BackupMode.entries) {
            val t = exported(mode)
            val source = engine.file(t, "import")
            source.writeBytes(rewriteBackupHeader(source.readBytes()) { h -> JsonObject(h + ("preferences" to
                JsonObject(h.getValue("preferences").jsonObject + ("autoCompleteEnabled" to JsonPrimitive(true))))) })
            val before = preferences.snapshot().settings
            assertTrue(engine.restore(t))
            assertEquals(before, preferences.snapshot().settings)
        }
    }
    @Test fun v1PublicImportNeverChangesLocalDataButInterruptedS5UndoStillRecovers() = runBlocking {
        val plan = fixture()
        // A cópia S5 (v1) só representa cores da paleta antiga; uma delas volta idêntica da recuperação.
        plans.observePlan(plan).first()!!.workouts.forEach { plans.setWorkoutColor(it.id, com.loggym.domain.model.LegacyWorkoutColors.light[it.position + 2]) }
        val t = exported(BackupMode.FULL)
        val source = engine.file(t, "import")
        source.writeBytes(rewriteBackupHeader(source.readBytes(), ::s5Header))
        val original = sessions.observeDraft().first()
        val settings = preferences.snapshot()
        assertTrue(runCatching { engine.restore(t) }.exceptionOrNull() is IncompatibleBackupVersion)
        assertEquals(original, sessions.observeDraft().first()); assertEquals(settings, preferences.snapshot())

        val applying = exported(BackupMode.FULL)
        plans.renamePlan(plan, "Destino anterior")
        preferences.setPrefillEnabled(!settings.settings.prefillEnabled)
        engine.checkpoint = { if (it == "room_applied") throw ProcessDeath() }
        assertTrue(runCatching { engine.restore(applying) }.exceptionOrNull() is ProcessDeath)
        val undo = engine.file(applying, "undo")
        undo.writeBytes(rewriteBackupHeader(undo.readBytes(), ::s5Header))
        db.withTransaction { db.openHelper.writableDatabase.execSQL("UPDATE restore_journal SET undo_sha256=? WHERE id=1", arrayOf(engine.hash(undo))) }
        restart()
        assertEquals("Destino anterior", plans.observePlan(plan).first()!!.name)
        assertEquals(!settings.settings.prefillEnabled, preferences.snapshot().settings.prefillEnabled)
        assertEquals(original!!.withoutPlannedData(), sessions.observeDraft().first())
    }

    /** UX-FB-25: backup v8 guarda índice ou automática; a importação grava o RGB que era exibido, como a migração 9→10. */
    @Test fun v8BackupColorsBecomeTheRgbTheyShowed() = runBlocking {
        val plan = fixture()
        val workouts = plans.observePlan(plan).first()!!.workouts
        plans.setWorkoutColor(workouts[0].id, com.loggym.domain.model.LegacyWorkoutColors.light[7])
        val t = exported(BackupMode.FULL)
        engine.file(t, "import").let { f -> f.writeBytes(rewriteBackupHeader(f.readBytes()) { JsonObject(it + ("version" to JsonPrimitive(8))) }) }
        assertTrue(engine.file(t, "import").readText().contains("\"color\":7"))
        assertTrue(engine.restore(t))
        val after = plans.observePlan(plan).first()!!.workouts
        assertEquals(com.loggym.domain.model.LegacyWorkoutColors.light[7], after[0].color)
        after.drop(1).forEach { assertEquals(com.loggym.domain.model.LegacyWorkoutColors.toRgb(null, it.position, it.name), it.color) }
        val sql = db.openHelper.writableDatabase
        fun count(query: String) = sql.query(query).use { it.moveToFirst(); it.getLong(0) }
        assertEquals(0L, count("SELECT COUNT(*) FROM workouts WHERE color IS NULL") + count("SELECT COUNT(*) FROM sessions WHERE workout_color IS NULL"))
        assertTrue(count("SELECT COUNT(*) FROM sessions s JOIN workouts w ON w.id = s.source_workout_id") > 0)
        assertEquals(0L, count("SELECT COUNT(*) FROM sessions s JOIN workouts w ON w.id = s.source_workout_id WHERE s.workout_color <> w.color"))
        // Exportar de novo produz v9 com as mesmas cores.
        val again = engine.file(exported(BackupMode.FULL), "import").readText()
        assertTrue(again.contains("\"color\":${com.loggym.domain.model.LegacyWorkoutColors.light[7]}"))
    }

    @Test fun committedRestoreInvalidatesDraftTimerEvenWithIdenticalSessionIdAndStartedAt() = runBlocking {
        fixture()
        val draft = sessions.observeDraft().first()!!
        val t = exported(BackupMode.FULL)

        // Simula tempo local acumulado para o mesmo (session_id, started_at) presente no backup.
        val baseMillis = draft.startedAt.toEpochMilli()
        draftTimerStore.ensureActive(draft.id, baseMillis, baseMillis)
        draftTimerStore.pause(draft.id, baseMillis, baseMillis + 600_000L)
        assertEquals(600_000L, draftTimerStore.read()!!.accumulatedMillis)

        // Restauração confirmada deve limpar o timer local mesmo com chaves idênticas.
        assertTrue(engine.restore(t))
        val restoredDraft = sessions.observeDraft().first()!!
        assertEquals(draft.id, restoredDraft.id)
        assertEquals(draft.startedAt, restoredDraft.startedAt)
        assertNull(draftTimerStore.read())
    }

    @Test fun rollbackPreservesDraftTimerWhileCommittedCrashRecoveryClearsIt() = runBlocking {
        fixture()
        val draft = sessions.observeDraft().first()!!
        val baseMillis = draft.startedAt.toEpochMilli()
        draftTimerStore.ensureActive(draft.id, baseMillis, baseMillis)
        draftTimerStore.pause(draft.id, baseMillis, baseMillis + 180_000L)

        // Falha antes de COMMITTED (rollback) preserva o cronômetro local.
        val rollbackToken = exported(BackupMode.FULL)
        engine.checkpoint = { if (it == "preferences_applied") throw IOException("simulada") }
        assertFalse(engine.restore(rollbackToken))
        assertEquals(180_000L, draftTimerStore.read()!!.accumulatedMillis)
        engine.checkpoint = {}

        // Morte do processo após COMMITTED limpa o cronômetro durante recover().
        val commitToken = exported(BackupMode.FULL)
        engine.checkpoint = { if (it == "committed") throw ProcessDeath() }
        assertTrue(runCatching { engine.restore(commitToken) }.exceptionOrNull() is ProcessDeath)
        restart()
        assertEquals(PersistencePhase.READY, coordinator.phase.value)
        assertNull(draftTimerStore.read())
    }

    @Test fun repositoryFinishAndDiscardClearDraftTimerWithoutAffectingOtherSessions() = runBlocking {
        fixture()
        val draft = sessions.observeDraft().first()!!
        val baseMillis = draft.startedAt.toEpochMilli()
        draftTimerStore.ensureActive(draft.id, baseMillis, baseMillis)
        draftTimerStore.pause(draft.id, baseMillis, baseMillis + 120_000L)

        // Descarte (como feito pela Home ou pela execução) limpa o registro da sessão descartada.
        assertTrue(sessions.discardSession(draft.id))
        assertNull(draftTimerStore.read())

        // Finalização também limpa o registro da sessão finalizada sem afetar outro session_id.
        val workoutId = plans.observeActivePlan().first()!!.workouts.first().id
        assertTrue(sessions.startSession(workoutId) is StartSessionResult.Started)
        val second = sessions.observeDraft().first()!!
        draftTimerStore.ensureActive(second.id, second.startedAt.toEpochMilli(), second.startedAt.toEpochMilli())
        sessions.saveSetAndSetCompleted(second.exercises.first().sets.first().id, SetValues(40.0, 10), true)
        assertEquals(FinishSessionResult.Finished, sessions.finishSession(second.id))
        assertNull(draftTimerStore.read())
    }

    /** UX-FB-31: o dia de início volta pelo v11; arquivo anterior não informa e deixa segunda; a reversão repõe o anterior. */
    @Test fun weekStartSurvivesRestoreRollbackAndLegacyFilesUseMonday() = runBlocking {
        fixture()
        suspend fun start() = preferences.snapshot().settings.weekStart
        preferences.setWeekStart(WeekStart.SUNDAY)
        val current = exported(BackupMode.FULL); val light = exported(BackupMode.WITHOUT_HISTORY); val v10 = exported(BackupMode.FULL)
        engine.file(v10, "import").let { f -> f.writeBytes(rewriteBackupHeader(f.readBytes()) { JsonObject(it + ("version" to JsonPrimitive(10))) }) }
        preferences.setWeekStart(WeekStart.SATURDAY)
        assertTrue(engine.restore(v10)); assertEquals(WeekStart.MONDAY, start())
        assertTrue(engine.restore(current)); assertEquals(WeekStart.SUNDAY, start())
        preferences.setWeekStart(WeekStart.SATURDAY)
        assertTrue(engine.restore(light)); assertEquals(WeekStart.SUNDAY, start())

        val sunday = exported(BackupMode.FULL)
        preferences.setWeekStart(WeekStart.SATURDAY)
        engine.checkpoint = { if (it == "preferences_applied") throw IOException("simulada") }
        assertFalse(engine.restore(sunday)); assertEquals(WeekStart.SATURDAY, start())
    }

    /** UX-FB-60: o jeito de anotar a carga e a classificação voltam iguais; um arquivo v16 entra com os volumes que o app mostrava. */
    @Test fun v17KeepsLoadModeAndV16IsAlignedOnce() = runBlocking {
        fixture()
        val exercise = (exercises.createCustom(ExerciseDraft("Leg press da casa", equipment = Equipment.MACHINE_PLATES, loadMode = LoadMode.PER_SIDE)) as SaveExerciseResult.Saved).exerciseId
        val native = db.withTransaction { com.loggym.data.repository.VariationStore(db).native("crossover", inLibrary = true).id }
        val session = sessions.observeDraft().first()!!.id
        for (id in listOf(exercise, native)) {
            val added = sessions.addExerciseToSession(session, id, ExerciseTarget.Repetitions(1, 10, 10, Duration.ZERO))!!
            sessions.saveSetAndSetCompleted(sessions.observeDraft().first()!!.exercises.single { it.id == added }.sets.single().id, SetValues(20.0, 10), true)
        }
        sessions.finishSession(session, partial = true)
        preferences.setMuscleClassification(MuscleClassification.RECORDED); preferences.setMirrorSidesEnabled(false)
        val before = sessions.observeSession(session).first()!!; val volume = sessions.observeHistory().first().first { it.id == session }.volumeKg
        val full = exported(BackupMode.FULL); val old = exported(BackupMode.FULL)
        // Um arquivo da versão anterior: sem os campos novos e com a polia que o treino guardava antes da 0.9.
        engine.file(old, "import").let { file ->
            val rewritten = rewriteBackupHeader(file.readBytes()) { JsonObject(it + ("version" to JsonPrimitive(16))) }
            file.writeBytes(rewritten) }
        engine.file(old, "import").let { file -> file.writeBytes(rewriteBackupRows(file.readBytes()) { line -> if ("\"recordType\":\"session_exercises\"" in line) line.replace("\"equipment\":\"cables\"", "\"equipment\":\"cable\"") else line }) }
        preferences.setMuscleClassification(MuscleClassification.CURRENT); preferences.setMirrorSidesEnabled(true); exercises.update(exercise, ExerciseDraft("Leg press da casa", equipment = Equipment.MACHINE_PLATES), recalculateHistory = true)
        assertTrue(engine.restore(full))
        assertEquals(before, sessions.observeSession(session).first()); assertEquals(volume, sessions.observeHistory().first().first { it.id == session }.volumeKg)
        assertEquals(LoadMode.PER_SIDE, db.exerciseDao().getById(exercise)!!.loadMode); assertEquals(MuscleClassification.RECORDED, preferences.snapshot().settings.muscleClassification)
        assertFalse(preferences.snapshot().settings.mirrorSidesEnabled)
        assertTrue(engine.restore(old))
        val opened = sessions.observeSession(session).first()!!
        assertEquals(Equipment.CABLES, opened.exercises.single { it.exerciseId == native }.equipment)
        assertTrue(opened.exercises.all { it.loadMode == null }); assertEquals(MuscleClassification.CURRENT, preferences.snapshot().settings.muscleClassification)
        assertTrue(preferences.snapshot().settings.mirrorSidesEnabled)
        assertEquals(before.exercises.map { it.sets }, opened.exercises.map { it.sets })
    }
}
