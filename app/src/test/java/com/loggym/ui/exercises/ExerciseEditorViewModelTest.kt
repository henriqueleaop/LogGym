package com.loggym.ui.exercises

import com.loggym.domain.model.Equipment
import com.loggym.domain.model.MuscleParticipations
import androidx.lifecycle.SavedStateHandle
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.MainDispatcherRule
import com.loggym.awaitFirst
import com.loggym.data.local.*
import com.loggym.data.repository.ExerciseRepositoryImpl
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.TrackingType
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationTrait
import com.loggym.domain.model.VariationTraits
import com.loggym.domain.repository.*
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ExerciseEditorViewModelTest {
    @get:Rule val main = MainDispatcherRule()
    private lateinit var db: LogGymDatabase
    @Before fun setup() { db = inMemoryDatabase() }
    @After fun close() { db.close() }
    @Test fun formSurvivesRecreationAndFailureThenCreatesOnlyOnce() = runTest {
        val state = SavedStateHandle()
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        var fail = true
        val flaky = object : ExerciseRepository by repository {
            override suspend fun createCustom(draft: ExerciseDraft): SaveExerciseResult {
                if (fail) throw java.io.IOException()
                return repository.createCustom(draft)
            }
        }
        val initial = ExerciseEditorViewModel(state, flaky)
        initial.update { it.copy(name = "Prancha S4", description = "Descrição", trackingType = TrackingType.TIME) }
        val vm = ExerciseEditorViewModel(state, flaky)
        assertEquals(initial.editor.value, vm.editor.value)
        vm.save()
        vm.failed.awaitFirst { it }
        vm.busy.awaitFirst { !it }
        assertEquals("Prancha S4", vm.editor.value.name)
        fail = false
        vm.save()
        val id = vm.savedId.awaitFirst { it != null }
        vm.busy.awaitFirst { !it }
        vm.save()
        assertEquals(id, ExerciseEditorViewModel(state, flaky).savedId.value)
        assertEquals(1, repository.observeAll().awaitFirst { list -> list.any { it.name == "Prancha S4" } }.count { it.name == "Prancha S4" })
    }

    @Test
    fun `criar exercicio valido persiste grupos musculares e retorna id - RF-13`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val vm = ExerciseEditorViewModel(SavedStateHandle(), repository)

        vm.update { it.copy(name = "Remada articulada").toggleGroup(MuscleGroup.BACK) }
        vm.save()

        val id = vm.savedId.awaitFirst { it != null }
        val created = repository.observeAll()
            .awaitFirst { list -> list.any { it.id == id } }
            .single { it.id == id }
        assertTrue(created.isCustom)
        assertEquals("Remada articulada", created.name)
        assertEquals(setOf(MuscleGroup.BACK), created.muscleGroups)
    }

    @Test
    fun `nome em branco ou duplicado mantem erro no formulario de criacao - RF-14 e RF-132`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val vm = ExerciseEditorViewModel(SavedStateHandle(), repository)

        vm.update { it.copy(name = "   ") }
        vm.save()
        assertEquals(EditorError.BLANK_NAME, vm.editor.awaitFirst { it.error != null }.error)
        assertNull(vm.savedId.value)
        // O formulário ignora edições enquanto a operação anterior está em andamento: espera terminar.
        vm.busy.awaitFirst { !it }

        vm.update { it.copy(name = "stiff com barra") }
        vm.save()
        assertEquals(EditorError.DUPLICATE_NAME, vm.editor.awaitFirst { it.error != null }.error)
        assertNull(vm.savedId.value)
    }

    private suspend fun custom(repository: ExerciseRepository, name: String, type: TrackingType = TrackingType.WEIGHT_REPS) =
        (repository.createCustom(ExerciseDraft(name, MuscleParticipations.of(MuscleGroup.BACK), "Original", type)) as SaveExerciseResult.Saved).exerciseId

    @Test
    fun `editar usa o mesmo formulario e grava no exercicio existente - RF-15`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val id = custom(repository, "Remada articulada")
        val vm = ExerciseEditorViewModel(SavedStateHandle(mapOf("exerciseId" to id)), repository)
        vm.load.awaitFirst { it == EditorLoad.READY }
        assertEquals("Remada articulada", vm.editor.value.name)
        assertEquals(mapOf(MuscleGroup.BACK to "1"), vm.editor.value.factors)
        assertFalse(vm.hasChanges)

        vm.update { it.copy(name = "Remada nova", description = "Pegada neutra") }
        assertTrue(vm.hasChanges)
        vm.save()
        assertEquals(id, vm.savedId.awaitFirst { it != null })
        val all = repository.observeAll().awaitFirst { list -> list.any { it.name == "Remada nova" } }
        assertEquals("Pegada neutra", all.single { it.id == id }.description)
        assertTrue(all.none { it.name == "Remada articulada" })
    }

    @Test
    fun `alteracoes nao salvas sobrevivem a recriacao e desfazer na mao deixa de contar como alteracao`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val id = custom(repository, "Remada articulada")
        val handle = SavedStateHandle(mapOf("exerciseId" to id))
        ExerciseEditorViewModel(handle, repository).also { vm ->
            vm.load.awaitFirst { it == EditorLoad.READY }
            vm.update { it.copy(name = "Rascunho") }
        }
        val restored = ExerciseEditorViewModel(handle, repository)
        restored.load.awaitFirst { it == EditorLoad.READY }
        assertEquals("Rascunho", restored.editor.value.name)
        assertTrue(restored.hasChanges)
        restored.update { it.copy(name = "Remada articulada") }
        assertFalse(restored.hasChanges)
    }

    @Test
    fun `nome duplicado na edicao mantem o formulario com erro - RF-132`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val vm = ExerciseEditorViewModel(SavedStateHandle(mapOf("exerciseId" to custom(repository, "Remada articulada"))), repository)
        vm.load.awaitFirst { it == EditorLoad.READY }
        vm.update { it.copy(name = "stiff com barra") }
        vm.save()
        assertEquals(EditorError.DUPLICATE_NAME, vm.editor.awaitFirst { it.error != null }.error)
        assertNull(vm.savedId.value)
    }

    @Test
    fun `exercicio inexistente nao abre para edicao`() = runTest {
        val vm = ExerciseEditorViewModel(SavedStateHandle(mapOf("exerciseId" to 999_999L)), ExerciseRepositoryImpl(db, db.exerciseDao()))
        vm.load.awaitFirst { it == EditorLoad.NOT_FOUND }
        vm.update { it.copy(name = "Alterado") }
        vm.save()
        assertFalse(vm.busy.value)
    }

    /** UX-FB-21. */
    @Test
    fun `nativo abre no mesmo formulario, salva e volta ao original, menos quando o nome esta ocupado`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val native = repository.observeAll().awaitFirst { it.isNotEmpty() }.single { it.catalog != null && it.name == "Stiff com barra" }
        suspend fun open() = ExerciseEditorViewModel(SavedStateHandle(mapOf("exerciseId" to native.id)), repository).also { vm -> vm.load.awaitFirst { it == EditorLoad.READY } }
        suspend fun stored() = repository.observeAll().first().single { it.id == native.id }
        open().let { vm ->
            vm.restoreOriginal() // sem alteração não há o que restaurar
            assertNull(vm.savedId.value)
            vm.update { it.copy(name = "Meu stiff") }
            vm.save(); vm.savedId.awaitFirst { it != null }
        }
        assertEquals("Meu stiff", stored().name); assertTrue(stored().isEditedNative); assertFalse(stored().isCustom)
        val other = custom(repository, native.name)
        open().let { vm ->
            vm.restoreOriginal()
            assertEquals(EditorError.ORIGINAL_NAME_TAKEN, vm.editor.awaitFirst { it.error != null }.error)
        }
        repository.deleteCustom(other)
        open().let { vm -> vm.restoreOriginal(); vm.savedId.awaitFirst { it != null } }
        assertEquals(native, stored())
    }

    /** UX-FB-23: sugestões acompanham o principal, mas um fator escolhido não muda sozinho. */
    @Test
    fun `principal sugere fatores sem apagar os escolhidos`() {
        val empty = ExerciseEditorState(null, name = "Puxada")
        val two = empty.toggleGroup(MuscleGroup.BICEPS).toggleGroup(MuscleGroup.BACK)
        assertEquals(mapOf(MuscleGroup.BICEPS to "1", MuscleGroup.BACK to "0,5"), two.factors)
        assertEquals(MuscleGroup.BICEPS, two.primaryGroup)
        val swapped = two.withPrimary(MuscleGroup.BACK)
        assertEquals(mapOf(MuscleGroup.BICEPS to "0,5", MuscleGroup.BACK to "1"), swapped.factors)
        val chosen = swapped.withFactor(MuscleGroup.BICEPS, "0,35").withPrimary(MuscleGroup.BICEPS)
        assertEquals(mapOf(MuscleGroup.BICEPS to "0,35", MuscleGroup.BACK to "0,5"), chosen.factors)
        // Tirar o principal passa a vez ao que sobrou; sem grupos não há principal.
        val alone = chosen.toggleGroup(MuscleGroup.BICEPS)
        assertEquals(MuscleGroup.BACK, alone.primaryGroup); assertEquals("1", alone.factors[MuscleGroup.BACK])
        assertEquals(MuscleParticipations.NONE, alone.toggleGroup(MuscleGroup.BACK).toDraft().muscles)
    }

    /** UX-FB-34: grupo ou subgrupos, nunca os dois; trocar de nível mantém principal e fator. */
    @Test fun `subgrupo assume o lugar do grupo e o ultimo desmarcado o devolve`() {
        val base = ExerciseEditorState(null).toggleGroup(MuscleGroup.BACK).toggleGroup(MuscleGroup.BICEPS).withFactor(MuscleGroup.BACK, "0,8")
        val lats = base.toggleGroup(MuscleGroup.LATS)
        assertEquals(MuscleParticipations(mapOf(MuscleGroup.LATS to 80, MuscleGroup.BICEPS to 50), MuscleGroup.LATS), lats.toDraft().muscles)
        val two = lats.toggleGroup(MuscleGroup.UPPER_BACK)
        assertEquals(mapOf(MuscleGroup.LATS to 80, MuscleGroup.BICEPS to 50, MuscleGroup.UPPER_BACK to 50), two.toDraft().muscles.factors)
        assertEquals(base.toDraft().muscles, two.toggleGroup(MuscleGroup.UPPER_BACK).toggleGroup(MuscleGroup.LATS).toDraft().muscles)
        // Tocar no grupo desmarca tudo dele.
        assertEquals(setOf<MuscleGroupId>(MuscleGroup.BICEPS), two.toggleGroup(MuscleGroup.BACK).toDraft().muscles.groups)
    }

    /** "Gerenciar grupos" abre por cima do formulário: o que for excluído lá sai daqui, sem perder o resto do que foi digitado. */
    @Test
    fun `grupo excluido com o formulario aberto passa para o principal`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val groups = com.loggym.data.repository.MuscleGroupRepositoryImpl(db, com.loggym.nativeGroupNames, com.loggym.domain.backup.PersistenceCoordinator())
        val teres = (groups.create("Redondo", MuscleGroup.BACK) as SaveMuscleGroupResult.Saved).id
        val core = (groups.create("Core") as SaveMuscleGroupResult.Saved).id
        val muscles = MuscleParticipations(mapOf(teres to 90, MuscleGroup.LATS to 40, core to 30), teres)
        val id = (repository.createCustom(ExerciseDraft("Puxada", muscles)) as SaveExerciseResult.Saved).exerciseId
        val handle = SavedStateHandle(mapOf("exerciseId" to id))
        val vm = ExerciseEditorViewModel(handle, repository)
        vm.load.awaitFirst { it == EditorLoad.READY }
        vm.onGroupsChanged(groups.observeCustom().first())
        assertFalse(vm.hasChanges)
        vm.update { it.copy(description = "Digitado").withFactor(MuscleGroup.LATS, "0,45") }
        groups.delete(groups.previewDeletion(teres)!!); groups.delete(groups.previewDeletion(core)!!)
        // Mesmo se o processo morreu na outra tela.
        val back = ExerciseEditorViewModel(SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) }), repository)
        back.load.awaitFirst { it == EditorLoad.READY }
        for (model in listOf(vm, back)) {
            model.onGroupsChanged(groups.observeCustom().first())
            assertEquals(mapOf<MuscleGroupId, String>(MuscleGroup.LATS to "0,45", MuscleGroup.BACK to "0,9"), model.editor.value.factors)
            assertEquals(MuscleGroup.BACK, model.editor.value.primaryGroup); assertEquals("Digitado", model.editor.value.description)
        }
        // Desfeito o que foi digitado, o formulário volta a ser igual ao que está gravado.
        vm.update { it.copy(description = "").withFactor(MuscleGroup.LATS, "0,4") }
        assertFalse(vm.hasChanges)
        back.save(); back.savedId.awaitFirst { it != null }
        assertEquals(mapOf<MuscleGroupId, Int>(MuscleGroup.BACK to 90, MuscleGroup.LATS to 45), repository.observeAll().first().single { it.id == id }.muscles.factors)
    }

    @Test
    fun `fator invalido impede salvar e sobrevive a recriacao`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val handle = SavedStateHandle()
        val vm = ExerciseEditorViewModel(handle, repository)
        vm.update { it.copy(name = "Puxada nova").toggleGroup(MuscleGroup.BACK).toggleGroup(MuscleGroup.BICEPS).withFactor(MuscleGroup.BICEPS, "1,2") }
        assertTrue(vm.editor.value.hasInvalidFactor)
        vm.save()
        assertFalse(vm.busy.value); assertNull(vm.savedId.value)
        val restored = ExerciseEditorViewModel(handle, repository)
        assertEquals(vm.editor.value, restored.editor.value)
        restored.update { it.withFactor(MuscleGroup.BICEPS, "0.25") }
        restored.save()
        val id = restored.savedId.awaitFirst { it != null }
        assertEquals(MuscleParticipations(mapOf(MuscleGroup.BACK to 100, MuscleGroup.BICEPS to 25), MuscleGroup.BACK),
            repository.observeAll().first().single { it.id == id }.muscles)
    }

    /** UX-FB-30: o cadastro de uma variação acompanha a combinação até a pessoa mexer no campo. */
    @Test
    fun `nova variacao de um pai sugere nome e participacao e recusa combinacao repetida`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val handle = SavedStateHandle(mapOf("baseKey" to "rosca_de_biceps"))
        val vm = ExerciseEditorViewModel(handle, repository)
        vm.load.awaitFirst { it == EditorLoad.READY }
        val library = vm.library.awaitFirst { it.bases.isNotEmpty() }
        assertFalse(vm.hasChanges)
        val martelo = library.base("rosca_de_biceps")!!.types.first { it.key == "martelo" }
        vm.update { it.copy(type = martelo, equipment = Equipment.KETTLEBELL, isUnilateral = false, isAlternating = false) }
        assertEquals("Rosca martelo com kettlebell", vm.editor.value.name)
        assertTrue(MuscleGroup.BRACHIORADIALIS in vm.editor.value.factors)
        vm.update { it.copy(name = "Do meu jeito") }
        vm.update { it.copy(equipment = Equipment.DUMBBELLS) }
        assertEquals("Do meu jeito", vm.editor.value.name)
        vm.update { it.copy(note = "cotovelo parado") }
        // Os halteres já existem na biblioteca de teste: não dá para criar outra igual.
        assertEquals("rosca_martelo", vm.conflict.awaitFirst { it != null }!!.let { c -> db.exerciseDao().getById(c.id)!!.nativeKey })
        vm.save(); assertNull(vm.savedId.value)
        vm.update { it.copy(equipment = Equipment.KETTLEBELL, newType = "") }
        vm.save(); assertNull(vm.savedId.value)
        vm.update { it.copy(newType = "Com pausa") }
        vm.conflict.awaitFirst { it == null }
        assertEquals(vm.editor.value, ExerciseEditorViewModel(SavedStateHandle(handle.keys().associateWith { handle.get<Any?>(it) }), repository)
            .also { restored -> restored.load.awaitFirst { it == EditorLoad.READY } }.editor.value)
        vm.save()
        val saved = db.exerciseDao().getById(vm.savedId.awaitFirst { it != null }!!)!!
        assertEquals("cotovelo parado", saved.userNote)
        assertEquals(listOf("Do meu jeito", "rosca_de_biceps", null, "Com pausa", true), listOf(saved.name, saved.baseKey, saved.variationKey, saved.variationName, saved.inLibrary))
    }

    /** UX-FB-59 e UX-FB-60: quem está com a participação sugerida acompanha o cotovelo, na variação nova e na existente; quem ajustou fica com o ajuste. */
    @Test
    fun `cotovelo e um braco ajustam a participacao sugerida e nunca a escolhida`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val vm = ExerciseEditorViewModel(SavedStateHandle(mapOf("baseKey" to "remada")), repository)
        vm.load.awaitFirst { it == EditorLoad.READY }
        val low = vm.library.awaitFirst { it.bases.isNotEmpty() }.base("remada")!!.types.first { it.key == "baixa" }
        val triangle = VariationTraits.of(VariationTrait.TRIANGLE)
        vm.update { it.copy(type = low, equipment = Equipment.CABLE, isUnilateral = false, traits = triangle) }
        vm.update { it.withExecution(com.loggym.domain.logic.Execution.UNILATERAL) }
        assertTrue(vm.editor.value.isUnilateral); assertTrue(vm.editor.value.traits.isEmpty)
        vm.update { it.copy(traits = VariationTraits.of(VariationTrait.SINGLE_HANDLE, VariationTrait.ELBOW_FLARED)) }
        assertEquals(MuscleGroup.RHOMBOIDS to "0,5", vm.editor.value.let { it.primaryGroup to it.factors[MuscleGroup.LATS] })
        assertEquals("Remada baixa unilateral com cotovelo aberto com manopla individual na polia", vm.editor.value.name)
        vm.save()
        val id = vm.savedId.awaitFirst { it != null }!!; val saved = db.exerciseDao().getById(id)!!
        val edit = ExerciseEditorViewModel(SavedStateHandle(mapOf("exerciseId" to id)), repository)
        edit.load.awaitFirst { it == EditorLoad.READY }; edit.library.awaitFirst { it.bases.isNotEmpty() }
        edit.update { it.copy(traits = it.traits.with(TraitKind.ELBOW, VariationTrait.ELBOW_TUCKED)) }
        assertEquals(MuscleGroup.LATS to "1", edit.editor.value.let { it.primaryGroup to it.factors[MuscleGroup.LATS] })
        // Voltar atrás devolve a participação de antes.
        edit.update { it.copy(traits = it.traits.with(TraitKind.ELBOW, VariationTrait.ELBOW_FLARED)) }
        assertEquals(saved.muscles, edit.editor.value.toMuscles())
        edit.update { it.withFactor(MuscleGroup.BICEPS, "0,25") }
        val chosen = edit.editor.value.toMuscles()
        edit.update { it.copy(traits = it.traits.with(TraitKind.ELBOW, VariationTrait.ELBOW_TUCKED)) }
        assertEquals(chosen, edit.editor.value.toMuscles())
        edit.save(); edit.savedId.awaitFirst { it != null }
        assertEquals(chosen, db.exerciseDao().getById(id)!!.muscles)
        assertEquals("elbow=tucked,handle=single", db.exerciseDao().getById(id)!!.traits.encode())
        assertEquals(triangle, vm.editor.value.copy(editingId = 1, isUnilateral = false, traits = triangle).withExecution(com.loggym.domain.logic.Execution.UNILATERAL).traits)
    }

    @Test
    fun `personalizado muda de pai com o mesmo id e pode voltar a ter o proprio`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val id = custom(repository, "Rosca da casa")
        suspend fun open() = ExerciseEditorViewModel(SavedStateHandle(mapOf("exerciseId" to id)), repository).also { vm ->
            vm.load.awaitFirst { it == EditorLoad.READY }; vm.library.awaitFirst { it.bases.isNotEmpty() } }
        val vm = open()
        vm.setBase(com.loggym.domain.logic.ExerciseSearch.BaseMatch(vm.library.value.base("rosca_de_biceps")!!))
        vm.update { it.copy(newType = "Da casa") }
        vm.save(); vm.savedId.awaitFirst { it != null }
        assertEquals("rosca_de_biceps" to "Da casa", db.exerciseDao().getById(id)!!.let { it.baseKey to it.variationName })
        assertTrue(db.exerciseDao().getCustomBases().isEmpty())

        val back = open(); back.setBase(null); back.save(); back.savedId.awaitFirst { it != null }
        val own = db.exerciseDao().getById(id)!!
        assertEquals("Rosca da casa", db.exerciseDao().getCustomBase(own.baseKey)!!.name)
        // Um pai novo não pode repetir o nome de outro.
        val taken = ExerciseEditorViewModel(SavedStateHandle(), repository)
        taken.update { it.copy(name = "Rosca") }; taken.save()
        assertEquals(EditorError.DUPLICATE_BASE, taken.editor.awaitFirst { it.error != null }.error)
    }

    /** UX-FB-60 (R40): com treinos feitos, mudar o que eles significam pergunta antes; as três respostas fazem o que dizem. */
    @Test
    fun `mudar uma variacao com treinos feitos pergunta o que fazer com eles`() = runTest {
        val repository = ExerciseRepositoryImpl(db, db.exerciseDao())
        val traits = VariationTraits.of(VariationTrait.ELBOW_TUCKED)
        suspend fun create(name: String, session: Long): Long {
            val id = (repository.createCustom(ExerciseDraft(name, MuscleParticipations.of(MuscleGroup.LATS), equipment = Equipment.KETTLEBELL, baseKey = "remada",
                type = com.loggym.domain.model.VariationType(null, name), traits = traits)) as SaveExerciseResult.Saved).exerciseId
            db.openHelper.writableDatabase.run {
                execSQL("INSERT INTO sessions (id,status,plan_name,workout_name,started_at,finished_at,is_partial,workout_color) VALUES ($session,'COMPLETED','P','A',1000,2000,0,1)")
                execSQL("INSERT INTO session_exercises (id,session_id,exercise_id,exercise_name,muscle_groups,position,target_sets,rep_min,rep_max,rest_seconds,tracking_type,equipment) VALUES ($session,$session,$id,'X','',0,3,8,12,90,'WEIGHT_REPS','kettlebell')")
            }
            return id
        }
        fun done(session: Long) = db.openHelper.writableDatabase.query("SELECT exercise_id, equipment, is_unilateral FROM session_exercises WHERE id = $session").use { it.moveToFirst(); Triple(it.getLong(0), it.getString(1), it.getInt(2)) }
        suspend fun open(id: Long) = ExerciseEditorViewModel(SavedStateHandle(mapOf("exerciseId" to id)), repository).also { vm ->
            vm.load.awaitFirst { it == EditorLoad.READY }; vm.library.awaitFirst { it.bases.isNotEmpty() } }

        val kept = create("Da casa A", 501)
        // Nome, observação e uma característica que faltava só descrevem melhor o mesmo exercício.
        open(kept).let { vm ->
            vm.update { it.copy(note = "banco 3", traits = it.traits.with(TraitKind.GRIP, VariationTrait.NEUTRAL)) }; vm.save()
            assertEquals(kept, vm.savedId.awaitFirst { it != null }); assertNull(vm.historyChange.value) }
        // Trocar o cotovelo informado pode ser outro exercício, mas não há conta a refazer.
        open(kept).let { vm ->
            vm.update { it.copy(traits = it.traits.with(TraitKind.ELBOW, VariationTrait.ELBOW_FLARED)) }; vm.save()
            assertEquals(HistoryChange(1, canCreate = true, canRecalculate = false), vm.historyChange.awaitFirst { it != null })
            assertEquals("Nada gravado antes da resposta", VariationTrait.ELBOW_TUCKED, db.exerciseDao().getById(kept)!!.traits[TraitKind.ELBOW]); assertNull(vm.savedId.value)
            vm.dismissHistoryChange(); assertNull(vm.historyChange.value)
            vm.busy.awaitFirst { !it }; vm.save(HistoryDecision.CREATE)
            val created = vm.savedId.awaitFirst { it != null }!!
            assertNotEquals(kept, created); assertEquals(VariationTrait.ELBOW_FLARED, db.exerciseDao().getById(created)!!.traits[TraitKind.ELBOW])
            assertEquals(VariationTrait.ELBOW_TUCKED, db.exerciseDao().getById(kept)!!.traits[TraitKind.ELBOW]); assertEquals(Triple(kept, "kettlebell", 0), done(501)) }
        val forward = create("Da casa B", 502)
        open(forward).let { vm ->
            vm.update { it.copy(equipment = Equipment.DUMBBELLS) }; vm.save()
            assertTrue(vm.historyChange.awaitFirst { it != null }!!.canRecalculate); vm.busy.awaitFirst { !it }
            vm.save(HistoryDecision.FORWARD); assertEquals(forward, vm.savedId.awaitFirst { it != null })
            assertEquals(Equipment.DUMBBELLS, db.exerciseDao().getById(forward)!!.equipment); assertEquals(Triple(forward, "kettlebell", 0), done(502)) }
        val redone = create("Da casa C", 503)
        open(redone).let { vm ->
            vm.update { it.withExecution(com.loggym.domain.logic.Execution.UNILATERAL) }; vm.save(); vm.historyChange.awaitFirst { it != null }; vm.busy.awaitFirst { !it }
            vm.save(HistoryDecision.RECALCULATE); assertEquals(redone, vm.savedId.awaitFirst { it != null }); assertEquals(Triple(redone, "kettlebell", 1), done(503)) }
    }
}
