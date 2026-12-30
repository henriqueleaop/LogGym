package com.loggym.data.local

import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.FakeUserPreferences
import com.loggym.data.repository.SessionRepositoryImpl
import com.loggym.domain.model.NativeField
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Regra da 0.6.1: o histórico acompanha o "unilateral" do exercício de origem, sem tocar no que não tem origem. */
@RunWith(AndroidJUnit4::class)
class NativeCatalogSyncTest {
    private val database = inMemoryDatabase()
    private val db get() = database.openHelper.writableDatabase
    private val sessions = SessionRepositoryImpl(database, database.sessionDao(), database.planDao(), fixedClock, FakeUserPreferences())

    @After fun close() { database.close() }

    private fun idOf(nativeKey: String) = db.query("SELECT id FROM exercises WHERE native_key = ?", arrayOf(nativeKey))
        .use { check(it.moveToFirst()) { "Nativo ausente: $nativeKey" }; it.getLong(0) }

    /** Treino concluído com uma série de 20 kg × 10 no exercício informado. */
    private fun completedSession(id: Long, exerciseId: Long?, unilateral: Boolean) {
        db.execSQL("INSERT INTO sessions (id,status,plan_name,workout_name,started_at,finished_at,is_partial) VALUES ($id,'COMPLETED','P','A',1000,2000,0)")
        db.execSQL("""INSERT INTO session_exercises (id,session_id,exercise_id,exercise_name,muscle_groups,position,target_sets,rep_min,rep_max,rest_seconds,tracking_type,is_unilateral)
            VALUES ($id,$id,$exerciseId,'X','',0,3,8,12,90,'WEIGHT_REPS',${if (unilateral) 1 else 0})""")
        db.execSQL("INSERT INTO session_sets (id,session_exercise_id,position,weight_kg,reps,is_completed,sides_split) VALUES ($id,$id,0,20,10,1,0)")
    }

    private suspend fun volume(id: Long) = sessions.observeHistory().first().single { it.id == id }.volumeKg

    /** UX-FB-60: abrir o app nunca refaz um treino concluído; o que está em andamento acompanha o catálogo. */
    @Test fun `sincronizar nao muda treino concluido e alinha o que esta em andamento`() = runTest {
        val unilateral = com.loggym.data.seed.NativeExercises.all.first { it.isUnilateral && it.trackingType.name == "WEIGHT_REPS" }
        completedSession(1, idOf(unilateral.key), unilateral = false)
        completedSession(2, idOf("supino_reto_halteres"), unilateral = false)
        completedSession(3, idOf("crossover"), unilateral = true)
        completedSession(4, idOf(unilateral.key), unilateral = false)
        db.execSQL("UPDATE sessions SET status = 'DRAFT', finished_at = NULL WHERE id = 4")
        db.execSQL("UPDATE exercises SET equipment = NULL, primary_group = NULL WHERE is_custom = 0")
        fun done() = db.query("SELECT is_unilateral, is_alternating, equipment, load_mode FROM session_exercises WHERE id < 4 ORDER BY id").use { c -> buildList { while (c.moveToNext()) add((0..3).map(c::getString)) } }
        val before = done(); val volumes = listOf(1L, 2L, 3L).map { volume(it) }
        assertEquals(listOf(200.0, 200.0, 400.0), volumes)

        NativeCatalogSync.sync(db)

        assertEquals(before, done()); assertEquals(volumes, listOf(1L, 2L, 3L).map { volume(it) })
        assertEquals("O cadastro acompanha o catálogo", com.loggym.domain.model.Equipment.DUMBBELLS, database.exerciseDao().getById(idOf("supino_reto_halteres"))!!.equipment)
        db.query("SELECT is_unilateral, equipment FROM session_exercises WHERE id = 4").use { it.moveToFirst(); assertEquals(1 to unilateral.equipment?.key, it.getInt(0) to it.getString(1)) }
    }

    /**
     * UX-FB-60: na chegada à v17, bancos e arquivos antigos recebem de uma vez o que as versões anteriores já mostravam: dois halteres,
     * duas polias e o unilateral do catálogo (RF-220 e UX-FB-14). O que a pessoa escolheu no cadastro prevalece.
     */
    @Test fun `alinhamento unico do historico da os volumes que o app ja mostrava`() = runTest {
        val unilateral = com.loggym.data.seed.NativeExercises.all.first { it.isUnilateral && it.trackingType.name == "WEIGHT_REPS" }
        completedSession(1, idOf(unilateral.key), unilateral = false)
        completedSession(2, idOf("supino_reto_halteres"), unilateral = false)
        completedSession(3, idOf("crossover"), unilateral = false)
        completedSession(4, idOf("puxada_frontal"), unilateral = false)
        completedSession(5, idOf("rosca_direta"), unilateral = false)
        completedSession(6, exerciseId = 99_999, unilateral = true)
        db.execSQL("UPDATE exercises SET equipment = 'dumbbells', overrides = 'equipment' WHERE native_key = 'rosca_direta'")
        db.execSQL("UPDATE exercises SET equipment = NULL WHERE native_key IN ('supino_reto_halteres', 'crossover')")
        val sets = db.query("SELECT * FROM session_sets ORDER BY id").use { c -> buildList { while (c.moveToNext()) add((0 until c.columnCount).map(c::getString)) } }

        HistoryVariationAlignment.run(db)

        assertEquals(listOf(400.0, 400.0, 400.0, 200.0, 400.0, 400.0), (1L..6L).map { volume(it) })
        assertEquals(sets, db.query("SELECT * FROM session_sets ORDER BY id").use { c -> buildList { while (c.moveToNext()) add((0 until c.columnCount).map(c::getString)) } })
    }

    @Test fun `snapshot sem exercicio de origem nao muda`() = runTest {
        completedSession(1, exerciseId = null, unilateral = true)
        completedSession(2, exerciseId = 99_999, unilateral = true)

        NativeCatalogSync.sync(db)

        assertEquals(400.0, volume(1)!!, 0.0)
        assertEquals(400.0, volume(2)!!, 0.0)
    }

    /** S18: banco de uma versão de teste com chaves que saíram do catálogo: nada em uso se perde e a segunda abertura não muda nada. */
    @Test fun `nativo de chave desconhecida em uso e adotado pelo nome ou vira personalizado`() = runTest {
        val known = com.loggym.data.seed.NativeExercises.byKey.getValue("supino_reto_halteres")
        val adopted = idOf(known.key)
        db.execSQL("UPDATE exercises SET native_key = 'chave_de_teste', user_note = 'nota' WHERE id = $adopted")
        db.execSQL("INSERT INTO exercises (id, name, muscle_groups, is_custom, native_key, tracking_type, is_unilateral) VALUES (6000, 'Só da versão de teste', '', 0, 'teste_a', 'WEIGHT_REPS', 0), (6001, 'Sem uso', '', 0, 'teste_b', 'WEIGHT_REPS', 0)")
        completedSession(1, exerciseId = 6000, unilateral = false)
        completedSession(2, exerciseId = adopted, unilateral = false)

        NativeCatalogSync.sync(db)

        val first = database.exerciseDao().observeAll().first()
        assertEquals(listOf(known.key, "nota"), first.single { it.id == adopted }.let { listOf(it.nativeKey, it.userNote) })
        assertEquals(listOf(true, null), first.single { it.id == 6000L }.let { listOf(it.isCustom, it.nativeKey) })
        assertEquals(0, first.count { it.id == 6001L })
        assertEquals(FullLibrary.natives.size + 1, first.size)
        assertEquals(listOf(6000L, adopted), listOf(1L, 2L).map { sessions.observeSession(it).first()!!.exercises.single().exerciseId })
        NativeCatalogSync.sync(db)
        assertEquals(first, database.exerciseDao().observeAll().first())
    }

    /** UX-FB-33: o que saiu da biblioteca fica onde houver qualquer uso e some de vez quando deixa de ser usado. */
    @Test fun `variacao retirada so sai do banco sem nenhum uso`() = runTest {
        val dao = database.exerciseDao()
        val retired = com.loggym.data.seed.NativeExercises.all.filter { it.retiredSince == 5 }.take(8)
        // Banco de antes da v5: todas presentes.
        retired.forEachIndexed { i, native ->
            db.execSQL("INSERT INTO exercises (id, name, muscle_groups, is_custom, native_key, tracking_type, is_unilateral) VALUES (?, ?, '', 0, ?, ?, 0)",
                arrayOf<Any?>(8000 + i, native.name, native.key, native.trackingType.key))
        }
        completedSession(1, exerciseId = 8000, unilateral = false)
        db.execSQL("INSERT INTO session_planned_exercises (session_id, exercise_id, exercise_name, muscle_groups, position, tracking_type, target_sets, rep_min, rep_max) VALUES (1, 8001, 'X', '', 0, 'WEIGHT_REPS', 3, 8, 12)")
        db.execSQL("INSERT INTO plans (id, name, is_active, created_at) VALUES (1, 'P', 1, 1)")
        db.execSQL("INSERT INTO workouts (id, plan_id, name, position) VALUES (1, 1, 'A', 0)")
        db.execSQL("INSERT INTO workout_exercises (workout_id, exercise_id, position, target_sets, rep_min, rep_max, rest_seconds) VALUES (1, 8002, 0, 3, 8, 12, 90)")
        db.execSQL("UPDATE exercises SET user_note = 'n' WHERE id = 8003")
        db.execSQL("UPDATE exercises SET overrides = 'name' WHERE id = 8004")
        db.execSQL("UPDATE exercises SET prefill_override = 0 WHERE id = 8005")
        suspend fun left() = dao.observeAll().first().map { it.id }.filter { it >= 8000 }.sorted()

        NativeCatalogSync.sync(db)
        assertEquals((8000L..8005L).toList(), left())
        assertEquals(retired[0].key, dao.getById(8000)!!.nativeKey)
        assertEquals(retired[0].muscles, dao.getById(8000)!!.muscles)

        db.execSQL("DELETE FROM sessions")
        db.execSQL("DELETE FROM workout_exercises")
        NativeCatalogSync.sync(db)
        // O que estava em um plano foi salvo na conversão e só sai se a pessoa tirar da biblioteca.
        assertEquals(listOf(8002L, 8003L, 8004L, 8005L), left())
        dao.setInLibrary(8002, false)
        NativeCatalogSync.sync(db)
        assertEquals(listOf(8003L, 8004L, 8005L), left())
    }

    /** RF-18: um personalizado com o nome de um nativo novo continua sendo do usuário, com histórico. */
    @Test fun `personalizado com nome de nativo prevalece`() = runTest {
        val native = com.loggym.data.seed.NativeExercises.all.last()
        db.execSQL("DELETE FROM exercises WHERE native_key = ?", arrayOf<Any?>(native.key))
        db.execSQL("INSERT INTO exercises (id, name, muscle_groups, is_custom, tracking_type, is_unilateral) VALUES (7000, ?, '', 1, 'WEIGHT_REPS', 0)", arrayOf<Any?>(native.name.uppercase()))

        NativeCatalogSync.sync(db)

        val all = database.exerciseDao().observeAll().first()
        assertEquals(0, all.count { it.nativeKey == native.key })
        assertEquals(true, all.single { it.id == 7000L }.isCustom)
    }

    /** UX-FB-21: atualizar o app traz valores novos para os campos intactos e nunca mexe nos escolhidos, nem nos vazios. */
    @Test fun `campos alterados pelo usuario ficam e os demais acompanham o catalogo`() = runTest {
        val dao = database.exerciseDao()
        val native = com.loggym.data.seed.NativeExercises.byKey.getValue("puxada_frontal")
        val id = idOf(native.key)
        val original = dao.getById(id)!!
        // Valores de um catálogo anterior em todos os campos.
        val old = original.copy(name = "Nome antigo", description = "Antiga", equipment = null, isUnilateral = true,
            muscleGroups = mapOf(com.loggym.domain.model.MuscleGroup.CHEST to 100), primaryGroup = com.loggym.domain.model.MuscleGroup.CHEST)
        dao.update(old)
        NativeCatalogSync.sync(db)
        assertEquals(original, dao.getById(id))

        val fields = mapOf<NativeField, (com.loggym.data.local.entity.ExerciseEntity) -> com.loggym.data.local.entity.ExerciseEntity>(
            NativeField.NAME to { it.copy(name = "Nome antigo") }, NativeField.DESCRIPTION to { it.copy(description = null) },
            NativeField.EQUIPMENT to { it.copy(equipment = null) }, NativeField.EXECUTION to { it.copy(isUnilateral = true) },
            NativeField.MUSCLES to { it.copy(muscleGroups = old.muscleGroups, primaryGroup = old.primaryGroup) })
        // Sozinho no pai: com outra variação igual, a execução escolhida levaria o tipo próprio (teste abaixo).
        db.execSQL("DELETE FROM exercises WHERE id <> $id")
        fields.forEach { (field, edit) ->
            dao.update(old.copy(description = null, overrides = setOf(field)))
            NativeCatalogSync.sync(db)
            assertEquals(field.name, edit(original).copy(overrides = setOf(field)), dao.getById(id))
        }
    }

    /** Nome repetido invalidaria o backup: o nome novo do catálogo espera o outro exercício liberá-lo. */
    /** UX-FB-50: quem usa o catálogo v9 ou v10 recebe a participação revista; a que a pessoa editou fica. */
    @Test fun `participacao revista chega ao nativo sem tocar na editada`() = runTest {
        val squat = idOf("agachamento_livre"); val calf = idOf("panturrilha_sentado"); val press = idOf("leg_press")
        listOf("agachamento_livre" to 9, "panturrilha_sentado" to 9, "leg_press" to 10).forEach { (key, version) ->
            val old = com.loggym.data.seed.NativeExercises.byKey.getValue(key).asOf(version).muscles
            db.execSQL("UPDATE exercises SET muscle_groups = ?, primary_group = ? WHERE native_key = ?", arrayOf<Any?>(Converters.encodeFactors(old.factors), old.primary!!.key, key))
        }
        db.execSQL("UPDATE exercises SET overrides = 'muscles' WHERE id = $calf")
        val kept = database.exerciseDao().getById(calf)

        NativeCatalogSync.sync(db)

        assertEquals(com.loggym.data.seed.NativeExercises.byKey.getValue("agachamento_livre").muscles.factors, database.exerciseDao().getById(squat)!!.muscleGroups)
        assertEquals(com.loggym.data.seed.NativeExercises.byKey.getValue("leg_press").muscles.factors, database.exerciseDao().getById(press)!!.muscleGroups)
        assertEquals(kept, database.exerciseDao().getById(calf))
    }

    /** UX-FB-56: a v12 chega aos nativos; a classificação que a pessoa escolheu, em nativo ou em exercício próprio, fica. */
    @Test fun `musculos separados chegam ao nativo sem tocar no que a pessoa marcou`() = runTest {
        val keys = listOf("rosca_martelo", "cadeira_abdutora", "rosca_martelo_com_corda_na_polia")
        keys.forEach { key ->
            val old = com.loggym.data.seed.NativeExercises.byKey.getValue(key).asOf(11).muscles
            db.execSQL("UPDATE exercises SET muscle_groups = ?, primary_group = ? WHERE native_key = ?", arrayOf<Any?>(Converters.encodeFactors(old.factors), old.primary!!.key, key))
        }
        db.execSQL("UPDATE exercises SET overrides = 'muscles' WHERE native_key = 'rosca_martelo_com_corda_na_polia'")
        db.execSQL("INSERT INTO exercises (id, name, muscle_groups, primary_group, is_custom, tracking_type) VALUES (7100, 'Abdução da casa', 'glute_med_min=50,abductors=100', 'abductors', 1, 'WEIGHT_REPS')")
        fun groups(where: String) = db.query("SELECT muscle_groups, primary_group FROM exercises WHERE $where").use { it.moveToFirst(); it.getString(0) to it.getString(1) }
        val edited = groups("native_key = 'rosca_martelo_com_corda_na_polia'")
        assertTrue("forearm_extensors=50" in edited.first)

        NativeCatalogSync.sync(db)

        assertEquals("biceps=50,brachialis=100,brachioradialis=100" to "brachialis", groups("native_key = 'rosca_martelo'"))
        assertEquals("glute_med_min=100" to "glute_med_min", groups("native_key = 'cadeira_abdutora'"))
        assertEquals(edited, groups("native_key = 'rosca_martelo_com_corda_na_polia'"))
        assertEquals("glute_med_min=50,abductors=100" to "abductors", groups("id = 7100"))
    }

    @Test fun `nome do catalogo em uso por outro exercicio nao e aplicado ate ficar livre`() = runTest {
        val dao = database.exerciseDao()
        val id = idOf("puxada_frontal"); val name = dao.getById(id)!!.name
        dao.update(dao.getById(id)!!.copy(name = "Nome antigo"))
        db.execSQL("INSERT INTO exercises (id, name, muscle_groups, is_custom, tracking_type) VALUES (7000, ?, '', 1, 'WEIGHT_REPS')", arrayOf<Any?>(name.uppercase()))
        NativeCatalogSync.sync(db)
        assertEquals("Nome antigo", dao.getById(id)!!.name)
        db.execSQL("DELETE FROM exercises WHERE id = 7000")
        NativeCatalogSync.sync(db)
        assertEquals(name, dao.getById(id)!!.name)
    }

    @Test fun `personalizados e observacoes do usuario sao preservados`() = runTest {
        val native = com.loggym.data.seed.NativeExercises.all.first { it.isUnilateral }
        db.execSQL("UPDATE exercises SET user_note = 'banco no 3', is_unilateral = 0 WHERE native_key = ?", arrayOf<Any?>(native.key))
        db.execSQL("INSERT INTO exercises (id, name, muscle_groups, is_custom, tracking_type, is_unilateral) VALUES (5000, 'Meu exercício', '', 1, 'WEIGHT_REPS', 1)")
        val key = com.loggym.domain.model.CustomExerciseBaseKey.ofExercise(5000)
        val before = database.exerciseDao().observeAll().first().map { if (it.id == 5000L) it.copy(baseKey = key, inLibrary = true) else it }

        NativeCatalogSync.sync(db)

        val after = database.exerciseDao().observeAll().first()
        assertFalse(before.first { it.nativeKey == native.key }.isUnilateral)
        assertEquals(before.map { if (it.nativeKey == native.key) it.copy(isUnilateral = true) else it }, after)
    }

    /** UX-FB-30: uma variação que ninguém salvou nem usa sai; salva ou usada, fica. */
    @Test fun `sem salvar nem usar a variacao sai e o pai vazio sai junto`() = runTest {
        val dao = database.exerciseDao(); val saved = idOf("supino_reto"); val used = idOf("supino_reto_halteres"); val unused = idOf("puxada_frontal")
        db.execSQL("UPDATE exercises SET in_library = 0 WHERE id IN ($used, $unused)")
        db.execSQL("INSERT INTO custom_exercise_bases (id, `key`, name) VALUES (1, 'base:a', 'Vazio'), (2, 'base:b', 'Com variação')")
        db.execSQL("INSERT INTO exercises (id, name, muscle_groups, is_custom, base_key, in_library) VALUES (9000, 'Solta', '', 1, 'base:a', 0), (9001, 'Salva', '', 1, 'base:b', 1)")
        completedSession(1, used, unilateral = false)
        NativeCatalogSync.sync(db)
        assertEquals(listOf(true, true, false, false, true), listOf(saved, used, unused, 9000L, 9001L).map { dao.getById(it) != null })
        assertEquals(false, dao.getById(used)!!.inLibrary)
        assertEquals(listOf("base:b"), dao.getCustomBases().map { it.key })
    }

    /** UX-FB-42: quem usava Prancha ou Dead bug encontra tudo em Abdominal, com os mesmos ids, treinos e observações. */
    @Test fun `abdominais de pais antigos passam para o pai unico sem unir historicos`() = runTest {
        val dao = database.exerciseDao(); val plank = idOf("prancha"); val side = idOf("prancha_lateral"); val cable = idOf("abdominal_polia"); val bug = idOf("dead_bug")
        val regrouped = com.loggym.data.seed.NativeExercises.all.filter { it.beforeRegroup != null && it in FullLibrary.natives }
        regrouped.forEach { db.execSQL("UPDATE exercises SET base_key = ?, variation_key = ? WHERE native_key = ?", arrayOf<Any?>(it.beforeRegroup!!.baseKey, it.beforeRegroup.typeKey, it.key)) }
        db.execSQL("UPDATE exercises SET user_note = 'cotovelo no colchonete' WHERE id = $side")
        db.execSQL("""INSERT INTO exercises (id, name, muscle_groups, is_custom, base_key, variation_key, variation_name, equipment, tracking_type, in_library) VALUES
            (9000, 'Prancha na bola', '', 1, 'prancha', NULL, 'Na bola', NULL, 'TIME', 1), (9001, 'Prancha com colete', '', 1, 'prancha', 'tradicional', NULL, 'ankle_weight', 'TIME', 1),
            (9002, 'Crunch no cabo', '', 1, 'abdominal', 'crunch', NULL, 'cable', 'WEIGHT_REPS', 1)""")
        db.execSQL("INSERT INTO exercise_base_notes (base_key, note) VALUES ('prancha', 'respirar'), ('dead_bug', '${"x".repeat(80)}'), ('abdominal', 'geral')")
        db.execSQL("UPDATE exercises SET user_note = 'própria' WHERE id = $bug")
        listOf(plank, side, cable, bug, 9000L, 9001L, 9002L).forEachIndexed { i, id -> completedSession(i + 1L, id, unilateral = false) }

        NativeCatalogSync.sync(db)

        val rows = dao.getAll().associateBy { it.id }
        fun place(id: Long) = rows.getValue(id).let { listOf(it.baseKey, it.variationKey, it.variationName) }
        assertEquals(listOf(listOf("abdominal", "prancha", null), listOf("abdominal", "prancha_lateral", null), listOf("abdominal", "crunch", null), listOf("abdominal", "dead_bug", null),
            listOf("abdominal", null, "Na bola"), listOf("abdominal", "prancha", null), listOf("abdominal", null, "Crunch no cabo")),
            listOf(plank, side, cable, bug, 9000L, 9001L, 9002L).map(::place))
        assertEquals((1L..7L).toList(), (1L..7L).filter { sessions.observeSession(it).first()!!.exercises.single().exerciseId == listOf(plank, side, cable, bug, 9000L, 9001L, 9002L)[it.toInt() - 1] })
        regrouped.forEach { assertEquals(it.key, it.combination, dao.getById(idOf(it.key))!!.combination) }
        // A observação do pai vai só para as variações dele; a que não cabe continua guardada.
        assertEquals(listOf("respirar", "cotovelo no colchonete · respirar", null, "própria", "respirar"), listOf(plank, side, cable, bug, 9000L).map { rows.getValue(it).userNote })
        assertEquals(setOf("dead_bug", "abdominal"), dao.observeBaseNotes().first().map { it.baseKey }.toSet())
        assertEquals(rows.size, rows.values.map { it.combination }.toSet().size)
        NativeCatalogSync.sync(db)
        assertEquals(rows, dao.getAll().associateBy { it.id })
    }

    /** UX-FB-59: a remada de um braço deixa de dizer triângulo, com o mesmo id e o mesmo treino; o que a pessoa informou fica. */
    @Test fun `pegador errado do catalogo sai sem tocar no historico nem no que foi informado`() = runTest {
        val dao = database.exerciseDao(); val row = idOf("remada_baixa_unilateral_na_polia"); val triceps = idOf("triceps_unilateral_na_polia"); val original = dao.getById(row)!!
        completedSession(1, row, unilateral = true)
        db.execSQL("UPDATE exercises SET traits = 'handle=triangle' WHERE id = $row")
        db.execSQL("UPDATE exercises SET traits = 'handle=straight_bar', overrides = 'traits' WHERE id = $triceps")
        val told = dao.getById(triceps)!!; val before = sessions.observeSession(1).first()!!.exercises.single()
        repeat(2) {
            NativeCatalogSync.sync(db)
            assertEquals(original, dao.getById(row)); assertEquals("", dao.getById(row)!!.traits.encode()); assertEquals(told, dao.getById(triceps))
            val after = sessions.observeSession(1).first()!!.exercises.single()
            assertEquals(row, after.exerciseId); assertEquals(before.sets, after.sets)
        }
    }

    /** Um nativo editado que ficou igual a outro continua separado, com o próprio histórico. */
    @Test fun `combinacao repetida muda so o tipo de quem foi editado`() = runTest {
        val dao = database.exerciseDao(); val barbell = idOf("supino_reto"); val dumbbells = idOf("supino_reto_halteres")
        completedSession(1, barbell, unilateral = false); completedSession(2, dumbbells, unilateral = false)
        db.execSQL("UPDATE exercises SET equipment = 'dumbbells', overrides = 'equipment', user_note = 'n' WHERE id = $barbell")
        val before = dao.getById(barbell)!!; val untouched = dao.getById(dumbbells)!!
        repeat(2) {
            NativeCatalogSync.sync(db)
            assertEquals(untouched, dao.getById(dumbbells))
            assertEquals(before.copy(variationKey = null, variationName = "Supino reto com barra"), dao.getById(barbell))
            assertEquals(listOf(barbell, dumbbells), listOf(1L, 2L).map { sessions.observeSession(it).first()!!.exercises.single().exerciseId })
        }
        val all = dao.getAll(); assertEquals(all.size, all.map { it.combination }.toSet().size)
    }
}
