package com.loggym.ui.exercises.picker

import androidx.lifecycle.SavedStateHandle
import com.loggym.data.seed.NativeExercises
import com.loggym.domain.logic.ExerciseSearch
import com.loggym.domain.logic.Execution
import com.loggym.domain.logic.VariationOptions
import com.loggym.domain.model.*
import com.loggym.ui.plans.TargetFormError
import org.junit.Assert.*
import org.junit.Test
import java.time.Duration

/** UX-FB-30: escolha guiada, sem banco nem tela. */
class ExercisePickerTest {
    private val curl = NativeExercises.basesByKey.getValue("rosca_de_biceps")
    private fun own(id: Long, type: String, equipment: Equipment?, name: String = "Minha $id", alternating: Boolean = false, inLibrary: Boolean = true) =
        Exercise(id, name, MuscleParticipations.of(MuscleGroup.BICEPS), null, null, true, equipment = equipment, isAlternating = alternating,
            baseKey = curl.key, type = curl.types.first { it.key == type }, inLibrary = inLibrary)
    private fun library(vararg own: Exercise) = ExerciseLibrary(NativeExercises.bases, own.toList())
    private val handle = SavedStateHandle()
    private val picker = ExercisePicker(handle)
    private val selection get() = checkNotNull(picker.state.value?.selection)
    private fun ExerciseLibrary.found(query: String) = search(query, null, MuscleHierarchy.NATIVE).first()
    private fun fill() = picker.target { it.withDefault() }

    @Test fun `rosca abre na forma mais comum e rosca martelo ja com o tipo`() {
        val library = library()
        picker.open(5)
        picker.pick(library.found("rosca"), library)
        val options = library.options(curl.key)!!
        assertEquals(options.types.first(), selection.form(options).type)
        assertTrue(options.types.mapNotNull { it.name }.containsAll(listOf("Direta", "Martelo", "Inclinada", "Scott")))
        picker.back(); assertNull(picker.state.value!!.selection)
        picker.pick(library.found("rosca martelo"), library)
        assertEquals("martelo", selection.typeKey)
        assertEquals(5L, picker.state.value!!.contextId)
    }

    @Test fun `combinacao do catalogo vira variacao nova sem salvar por padrao`() {
        val library = library()
        picker.open(); picker.pick(library.found("rosca martelo"), library)
        assertNull(picker.confirm(library, PickerRules()))
        assertEquals(TargetFormError.MISSING_SETS, selection.targetError)
        fill()
        val picked = picker.confirm(library, PickerRules())!!
        val choice = picked.choice as ExerciseChoice.New
        assertFalse(choice.saveToLibrary)
        assertEquals(InputRules.DEFAULT_TARGET, picked.target)
        val native = NativeExercises.byCombination.getValue(choice.draft.combination)
        assertEquals(native.muscles, choice.draft.muscles)
        assertEquals(native.trackingType, choice.draft.trackingType)
    }

    @Test fun `mesma combinacao reaproveita a existente mesmo escolhida pelas opcoes`() {
        val mine = own(9, "martelo", Equipment.KETTLEBELL, inLibrary = false)
        val library = library(mine)
        val options = library.options(curl.key)!!
        picker.open(); picker.pick(library.found("rosca"), library)
        val form = options.withEquipment(options.withType(selection.form(options), mine.type), Equipment.KETTLEBELL).copy(execution = Execution.BILATERAL)
        picker.change { it.with(form).copy(save = true, muscles = EditedMuscles.from(MuscleParticipations.of(MuscleGroup.CHEST))).aligned(options) }
        assertNull("A participação de uma existente não muda aqui", selection.muscles)
        fill()
        assertEquals(ExerciseChoice.Existing(9, saveToLibrary = true), picker.confirm(library, PickerRules())!!.choice)
        // Outro equipamento é outra variação.
        picker.change { it.with(form.copy(equipment = Equipment.EZ_BAR)).aligned(options) }
        assertTrue(picker.confirm(library, PickerRules())!!.choice is ExerciseChoice.New)
    }

    @Test fun `tipo novo pede nome, aceita participacao propria e nao repete um tipo existente`() {
        val library = library()
        val options = library.options(curl.key)!!
        picker.open(); picker.pick(library.found("rosca"), library); fill()
        picker.change { it.copy(newType = "") .aligned(options) }
        assertNull(picker.confirm(library, PickerRules()))
        val muscles = MuscleParticipations.of(MuscleGroup.BICEPS, MuscleGroup.FOREARMS)
        picker.change { it.copy(newType = "  Com   toalha ", muscles = EditedMuscles.from(muscles)).aligned(options) }
        val draft = (picker.confirm(library, PickerRules())!!.choice as ExerciseChoice.New).draft
        assertEquals(VariationType(null, "Com toalha"), draft.type)
        assertEquals(muscles, draft.muscles)
        picker.change { it.copy(newType = "MARTELO").aligned(options) }
        assertEquals("martelo", (picker.confirm(library, PickerRules())!!.choice as ExerciseChoice.New).draft.type.key)
        picker.change { it.copy(muscles = selection.muscles!!.copy(factors = selection.muscles!!.factors.mapValues { "9" })) }
        assertNull(picker.confirm(library, PickerRules()))
    }

    @Test fun `trocar variacao abre na atual e so confirma depois de mudar`() {
        val current = own(3, "direta", Equipment.BARBELL); val other = own(4, "direta", Equipment.EZ_BAR)
        val library = library(current, other)
        val options = library.options(curl.key)!!
        val rules = PickerRules("Minha 3", 3, keepTargetFor = TrackingType.WEIGHT_REPS, excluded = setOf(3, 4))
        picker.openVariation(current, library, replacingId = 30)
        assertEquals(VariationOptions.formOf(current), selection.form(options))
        assertNull(picker.confirm(library, rules))
        picker.change { it.with(VariationOptions.formOf(other)).aligned(options) }
        assertNull("Já está no treino", picker.confirm(library, rules))
        val picked = picker.confirm(library, rules.copy(excluded = setOf(3)))!!
        assertEquals(ExerciseChoice.Existing(4), picked.choice); assertNull("A meta atual continua", picked.target)
        // No histórico só vale o mesmo tipo de registro.
        assertNull(picker.confirm(library, PickerRules("x", 3, requiredType = TrackingType.TIME, withTarget = false)))
        picker.back(); assertNull(picker.state.value)
    }

    @Test fun `estado inteiro volta depois do processo encerrado e o cadastrado ja abre escolhido`() {
        val library = library(own(9, "martelo", Equipment.KETTLEBELL))
        picker.open(7, 8); picker.onQuery("rosca"); picker.onGroup(MuscleGroup.BICEPS); picker.rememberPosition(3, 12)
        picker.pick(library.found("rosca"), library); fill()
        picker.change { it.copy(save = true, newType = "Com pausa", muscles = EditedMuscles.from(MuscleParticipations.of(MuscleGroup.BICEPS))) }
        val restored = ExercisePicker(SavedStateHandle(handle.keys().associateWith { handle.get<Any>(it) }))
        assertEquals(picker.state.value, restored.state.value)
        assertEquals(3 to 12, restored.index to restored.offset)

        restored.back(); restored.suspend(); restored.resume(9, ExerciseLibrary())
        assertNull(restored.state.value!!.selection)
        restored.resolveCreated(library)
        fun ExercisePicker.existing() = state.value!!.selection!!.let { s -> library.options(curl.key)!!.let { it.resolve(s.form(it)).existing?.id } }
        assertEquals(9L, restored.existing())
        assertEquals("rosca", restored.state.value!!.query)
        restored.close(); assertNull(ExercisePicker(SavedStateHandle()).state.value)
    }

    @Test fun `meta acompanha registro e execucao sem perder o digitado`() {
        val plank = NativeExercises.basesByKey.getValue("prancha")
        val library = library()
        picker.open(); picker.pick(library.found("rosca"), library)
        val options = library.options(curl.key)!!
        picker.target { it.copy(sets = "4", restSeconds = "75") }
        picker.change { it.copy(execution = Execution.UNILATERAL).aligned(options) }
        assertEquals(listOf("4", "75", true), selection.target.let { listOf(it.sets, it.restSeconds, it.unilateral) })
        picker.pick(ExerciseSearch.BaseMatch(plank), library)
        assertEquals(TrackingType.TIME, selection.target.trackingType)
        picker.target { it.copy(sets = "2", durationSeconds = "40", restSeconds = "30") }
        assertEquals(ExerciseTarget.Timed(2, 40, Duration.ofSeconds(30), selection.target.let { if (it.unilateral) it.sideRestValue else null }),
            picker.confirm(library, PickerRules())!!.target)
    }

    /** Tudo que o catálogo oferece precisa ser alcançável pelas opções comuns, sem "Outro". */
    @Test fun `toda combinacao do catalogo e alcancavel pela tela`() {
        NativeExercises.bases.filterNot { it.isRetired }.forEach { base ->
            val options = VariationOptions(base, emptyList())
            base.common.forEach { variation ->
                val execution = Execution.of(variation.isUnilateral, variation.isAlternating)
                assertTrue(variation.nativeKey, variation.type.id in options.types.map { it.id } && variation.equipment in options.equipments(variation.type) &&
                    execution in options.executions(variation.type, variation.equipment))
            }
            assertEquals(base.key, base.common.size == 1, options.isSingle)
        }
    }

    @Test fun `filtro de grupo inclui variacao propria e tipo de registro limita os pais`() {
        val library = library(own(9, "martelo", Equipment.KETTLEBELL).copy(muscles = MuscleParticipations.of(MuscleGroup.CHEST)))
        fun keys(group: MuscleGroupId?, type: TrackingType? = null) = library.search("", group, MuscleHierarchy.NATIVE, type).map { it.base.key }
        assertTrue(curl.key in keys(MuscleGroup.CHEST) && curl.key in keys(MuscleGroup.BICEPS))
        assertFalse(curl.key in keys(MuscleGroup.CALVES))
        assertTrue("prancha" in keys(null, TrackingType.TIME)); assertFalse(curl.key in keys(null, TrackingType.TIME))
        assertEquals(48, keys(null).size)
    }
}
