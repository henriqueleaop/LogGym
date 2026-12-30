package com.loggym.ui.exercises.picker

import androidx.lifecycle.SavedStateHandle
import com.loggym.data.seed.NativeExercises
import com.loggym.domain.logic.Execution
import com.loggym.domain.logic.VariationForm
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
        picker.target { it.copy(sets = "") }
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
        assertNull("O que foi digitado para outra variação não passa para esta", selection.muscles)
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

    @Test fun `na atual da para mudar so a participacao e outra gravada comeca com a dela`() {
        val current = own(3, "direta", Equipment.BARBELL); val other = own(4, "direta", Equipment.EZ_BAR)
        val library = library(current, other)
        val options = library.options(curl.key)!!
        val rules = PickerRules("Minha 3", 3, keepTargetFor = TrackingType.WEIGHT_REPS, excluded = setOf(3))
        fun edited(muscles: MuscleParticipations) = EditedMuscles.from(muscles).copy(exerciseId = 3)
        fun problem() = selection.problem(options.resolve(selection.form(options)), rules)
        picker.openVariation(current, library, replacingId = 30)
        picker.change { it.copy(muscles = edited(current.muscles)).aligned(options) }
        assertEquals("Abrir a edição sem mudar nada não é uma troca", PickProblem.CURRENT, problem())
        picker.change { it.copy(muscles = it.muscles!!.copy(factors = it.muscles.factors.mapValues { "9" })) }
        assertEquals(PickProblem.INVALID_MUSCLES, problem()); assertNull(picker.confirm(library, rules))
        val muscles = MuscleParticipations.of(MuscleGroup.BICEPS, MuscleGroup.CHEST)
        picker.change { it.copy(muscles = edited(muscles)).aligned(options) }
        assertNull(problem())
        val picked = picker.confirm(library, rules)!!
        assertEquals(ExerciseChoice.Existing(3, muscles = muscles), picked.choice); assertNull(picked.target)
        picker.change { it.with(VariationOptions.formOf(other)).aligned(options) }
        assertNull(selection.muscles); assertEquals(ExerciseChoice.Existing(4), picker.confirm(library, rules)!!.choice)
    }

    @Test fun `a meta e uma segunda etapa que volta para a variacao sem perder nada`() {
        val library = library(own(3, "direta", Equipment.BARBELL))
        picker.open(); picker.pick(library.found("rosca martelo"), library)
        assertFalse(selection.onTarget)
        picker.toTarget(); picker.target { it.copy(sets = "5") }
        assertTrue(ExercisePicker(SavedStateHandle(handle.keys().associateWith { handle.get<Any>(it) })).state.value!!.selection!!.onTarget)
        picker.back()
        assertFalse(selection.onTarget); assertEquals("5", selection.target.sets); assertEquals("martelo", selection.typeKey)
        // Sair vale em qualquer etapa: volta à lista ou, em "Trocar variação", fecha.
        picker.toTarget(); picker.leave(); assertNull(picker.state.value!!.selection)
        picker.openVariation(library.exercises.single(), library); picker.toTarget(); picker.back(); assertFalse(selection.onTarget)
        picker.toTarget(); picker.leave(); assertNull(picker.state.value)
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
        val library = library()
        picker.open(); picker.pick(library.found("rosca"), library)
        val options = library.options(curl.key)!!
        picker.target { it.copy(sets = "4", restSeconds = "75") }
        picker.change { it.copy(execution = Execution.UNILATERAL).aligned(options) }
        assertEquals(listOf("4", "75", true), selection.target.let { listOf(it.sets, it.restSeconds, it.unilateral) })
        picker.pick(library.found("prancha"), library)
        assertEquals(TrackingType.TIME, selection.target.trackingType)
        picker.target { it.copy(sets = "2", durationSeconds = "40", restSeconds = "30") }
        assertEquals(ExerciseTarget.Timed(2, 40, Duration.ofSeconds(30), selection.target.let { if (it.unilateral) it.sideRestValue else null }),
            picker.confirm(library, PickerRules())!!.target)
    }

    @Test fun `a meta ja comeca no padrao de cada registro e voltar ao anterior traz o que havia`() {
        val library = library()
        fun valid() = (selection.target.validate() as com.loggym.ui.plans.TargetFormResult.Valid).target
        picker.open(); picker.pick(library.found("prancha"), library)
        assertEquals(ExerciseTarget.Timed(3, 30, Duration.ofSeconds(90)), valid())
        picker.pick(library.found("supra"), library)
        assertEquals(InputRules.DEFAULT_TARGET, valid())
        val options = library.options("abdominal")!!
        fun type(key: String) = picker.change { it.with(options.withType(it.form(options), options.types.first { type -> type.key == key })).aligned(options) }
        picker.target { it.copy(repMin = "15", repMax = "20") }
        type("prancha"); assertEquals(30, valid().durationSeconds); assertEquals(TrackingType.TIME, valid().trackingType)
        type("crunch"); assertEquals(15 to 20, valid().repMin to valid().repMax)
    }

    @Test fun `pegada e abertura se combinam e cada combinacao e outra variacao`() {
        val row = NativeExercises.basesByKey.getValue("remada")
        val type = row.types.first { it.key == "cavalinho_com_apoio" }
        fun own(id: Long, vararg traits: VariationTrait) = Exercise(id, "Cavalinho $id", MuscleParticipations.of(MuscleGroup.BACK), null, null, true, equipment = Equipment.MACHINE,
            baseKey = row.key, type = type, traits = VariationTraits.of(*traits))
        val options = VariationOptions(row, listOf(own(1, VariationTrait.WIDE, VariationTrait.PRONATED), own(2, VariationTrait.WIDE, VariationTrait.SEMI_PRONATED)))
        val plain = VariationForm(type, Equipment.MACHINE, Execution.BILATERAL)
        fun existing(vararg traits: VariationTrait) = options.resolve(plain.copy(traits = VariationTraits.of(*traits))).existing?.id
        assertEquals(listOf(1L, 2L), listOf(existing(VariationTrait.PRONATED, VariationTrait.WIDE), existing(VariationTrait.WIDE, VariationTrait.SEMI_PRONATED)))
        assertNull(existing(VariationTrait.WIDE)); assertNull("Não informado não é pronada", existing())
        assertEquals("remada_cavalinho_com_apoio_de_peito", options.resolve(plain).catalog!!.nativeKey)
        // As que combinam com o exercício ficam à vista; o apoio o tipo já diz, e pegador só existe em polia e máquina.
        assertEquals(listOf(TraitKind.WIDTH, TraitKind.GRIP, TraitKind.HANDLE, TraitKind.ELBOW, TraitKind.PULL), options.mainTraitKinds(plain))
        assertEquals(listOf(TraitKind.GRASP, TraitKind.POSITION, TraitKind.BENCH, TraitKind.SCAPULA, TraitKind.PATH, TraitKind.RANGE), options.traitKinds(plain) - options.mainTraitKinds(plain).toSet())
        assertFalse(TraitKind.HANDLE in options.traitKinds(plain.copy(equipment = Equipment.BARBELL)))
        assertTrue(TraitKind.PULLEY in options.traitKinds(plain.copy(equipment = Equipment.CABLE)))
        // Uma rosca direta com pegada neutra seria a martelo.
        val curls = VariationOptions(curl, emptyList())
        val direct = VariationForm(curl.types.first { it.key == "direta" }, Equipment.CABLE, Execution.BILATERAL)
        assertEquals(listOf(VariationTrait.SEMI_PRONATED, VariationTrait.SEMI_SUPINATED, VariationTrait.SUPINATED, VariationTrait.ROTATING), curls.traitOptions(direct, TraitKind.GRIP))
        // Numa barra as mãos não giram; a mista só existe onde ela segura a barra.
        assertFalse(VariationTrait.ROTATING in curls.traitOptions(direct.copy(equipment = Equipment.BARBELL), TraitKind.GRIP))
        val pulls = VariationOptions(NativeExercises.basesByKey.getValue("levantamento_terra"), emptyList())
        assertTrue(VariationTrait.MIXED in pulls.traitOptions(VariationForm(pulls.types.first { it.key == "convencional" }, Equipment.BARBELL, Execution.BILATERAL), TraitKind.GRIP))
    }

    private val curls = VariationOptions(curl, emptyList())
    private fun VariationOptions.start(style: String) = base.types.first { it.key == style }.let { type -> VariationOptions.formOf(base.common.first { it.type == type }) }
    private fun VariationOptions.at(style: String, place: String, from: VariationForm = start(style)) =
        movements().first { it.style?.key == style }.let { movement -> withPlace(from, movement, movement.places.first { it.type.key == place }) }

    /** UX-FB-65: o pedido literal, "Rosca Martelo no Scott". */
    @Test fun `martelo no scott e uma variacao so venha de onde vier`() {
        val hammer = curls.at("martelo", "scott")
        assertEquals("rosca_martelo_scott_com_halteres", curls.resolve(hammer).catalog!!.nativeKey)
        assertEquals(listOf("scott", VariationTraits.of(VariationTrait.NEUTRAL), Equipment.DUMBBELLS), listOf(hammer.type.key, hammer.traits, hammer.equipment))
        // Escolher a pegada neutra no Scott chega à mesma, que passa a aparecer como Martelo.
        val scott = curls.at("direta", "scott", curls.start("martelo").copy(type = curl.types.first { it.key == "direta" }, traits = VariationTraits.NONE))
        assertEquals(listOf(Equipment.DUMBBELLS, null), listOf(scott.equipment, scott.traits[TraitKind.GRIP]))
        assertNotEquals("Sem a mão neutra, o principal volta a ser o bíceps", curls.resolve(hammer).muscles, curls.resolve(scott).muscles)
        assertEquals("Direta", curls.movementOf(scott).name)
        val neutral = scott.copy(traits = scott.traits.with(TraitKind.GRIP, VariationTrait.NEUTRAL))
        assertEquals(hammer.key(curl.key), neutral.key(curl.key)); assertEquals("Martelo", curls.movementOf(neutral).name)
        assertEquals(curls.resolve(hammer).muscles, curls.resolve(neutral).muscles)
        // Trocar o jeito fica no banco; voltar a "Livre" é a martelo comum, sem dizer a pegada duas vezes.
        val movements = curls.movements()
        assertEquals("scott" to VariationTrait.PRONATED, curls.withMovement(hammer, movements.first { it.name == "Inversa" }).let { it.type.key to it.traits[TraitKind.GRIP] })
        assertEquals("scott" to null, curls.withMovement(hammer, movements.first { it.name == "Direta" }).let { it.type.key to it.traits[TraitKind.GRIP] })
        assertEquals("rosca_martelo", curls.resolve(curls.at("martelo", "martelo", hammer)).catalog!!.nativeKey)
        // O que não é do jeito fica como estava.
        assertEquals(VariationTrait.SUPINATED, curls.at("direta", "inclinada", curls.start("direta").copy(traits = VariationTraits.of(VariationTrait.SUPINATED))).traits[TraitKind.GRIP])
        // Trocar de equipamento não desfaz o Martelo.
        assertEquals("Martelo", curls.movementOf(curls.withEquipment(hammer, Equipment.CABLE)).name)
    }

    @Test fun `buscar rosca martelo no scott abre a escolha ja pronta`() {
        val library = library()
        picker.open(); picker.pick(library.found("Rosca Martelo no Scott"), library)
        val options = library.options(curl.key)!!
        assertEquals("Rosca martelo Scott", curl.titleOf(selection.form(options).type, selection.form(options).traits))
        assertEquals("Martelo", options.movementOf(selection.form(options)).name)
    }

    @Test fun `todo jeito combina com toda posicao e continua nela`() {
        assertEquals(setOf("flexao_de_bracos", "rosca_de_biceps"), NativeExercises.bases.filter { base -> base.typeInfo.values.any { it.axis != null } }.map { it.key }.toSet())
        val titles = listOf("rosca_de_biceps", "flexao_de_bracos").flatMap { key ->
            val options = VariationOptions(NativeExercises.basesByKey.getValue(key), emptyList())
            val movements = options.movements()
            assertEquals(key, if (key == "rosca_de_biceps") listOf("Direta", "Martelo", "Inversa") else listOf("Tradicional", "Diamante"), movements.map { it.name })
            movements.flatMap { movement -> movement.places.map { place ->
                val form = options.withPlace(options.start(movement.style!!.key!!), movement, place)
                val where = "${movement.name} em ${place.name}"
                assertEquals(where, movement.name to place.type, options.movementOf(form).name to form.type)
                assertTrue(where, form.equipment in options.equipments(form) && form.execution in options.executions(form, form.equipment))
                // Trocar o jeito não tira da posição.
                movements.forEach { other -> options.withMovement(form, other).let { next ->
                    assertEquals("$where para ${other.name}", other.name to (if (place.type == movement.style) other.style else place.type), options.movementOf(next).name to next.type) } }
                options.base.titleOf(form.type, form.traits)
            } }
        }
        assertEquals("Dois lugares com o mesmo nome", titles.size, titles.toSet().size)
        assertTrue(titles.toString(), titles.containsAll(listOf("Rosca martelo Scott", "Rosca inversa Scott", "Rosca martelo inclinada", "Rosca martelo na polia alta", "Rosca martelo Bayesian",
            "Flexão diamante com joelhos apoiados", "Flexão diamante declinada")))
        assertTrue(titles.maxOf { it.length } <= 45)
    }

    @Test fun `equipamento comum do martelo na posicao nao inventa barra nem polia`() {
        assertEquals(setOf<Equipment?>(Equipment.DUMBBELL, Equipment.DUMBBELLS), curls.equipments(curls.at("martelo", "scott")).toSet())
        assertTrue(Equipment.BARBELL in curls.equipments(curls.at("direta", "scott")))
        assertEquals(setOf(Equipment.CABLE, Equipment.CABLES).intersect(curls.equipments(curls.at("martelo", "polia_alta")).toSet()), curls.equipments(curls.at("martelo", "polia_alta")).toSet())
    }

    @Test fun `nome do app para martelo no scott diz as duas coisas`() {
        val form = curls.at("martelo", "scott").copy(equipment = Equipment.KETTLEBELL)
        fun draft(name: VariationForm) = VariationDraft(curl.key, name.type, name.equipment, false, false, traits = name.traits)
        assertEquals("Rosca martelo Scott com kettlebell", curl.suggestName(draft(form)))
        assertTrue(curl.isSuggestedName("Rosca martelo Scott com kettlebell (2)", draft(form)))
        // O nome que a versão anterior dava continua sendo do app.
        assertTrue(curl.isSuggestedName(com.loggym.domain.logic.VariationNames.suggest(curl.name, draft(form)), draft(form)))
        assertFalse(curl.isSuggestedName("Scott da Smart", draft(form)))
        assertEquals("Martelo Scott", curl.typeLabel(form.type, form.traits)); assertEquals("Scott", curl.typeLabel(form.type, VariationTraits.NONE))
        assertEquals("Rosca martelo Scott", NativeExercises.byKey.getValue("rosca_martelo_scott_unilateral_com_halter").catalog.title)
    }

    private val rows = VariationOptions(NativeExercises.basesByKey.getValue("remada"), emptyList())
    private fun row(key: String, equipment: Equipment, execution: Execution = Execution.BILATERAL, vararg traits: VariationTrait) =
        VariationForm(rows.types.first { it.key == key }, equipment, execution, VariationTraits.of(*traits))
    private fun back(form: VariationForm) = rows.resolve(form).muscles.let { m -> listOf(MuscleGroup.LATS, MuscleGroup.RHOMBOIDS, MuscleGroup.TRAPS_MID_LOWER).map { m.factors[it] } }

    /** UX-FB-60: cada pegador só onde existe. Quem já informou outro continua vendo o que informou. */
    @Test fun `pegador da maquina, tornozeleira e corda so aparecem onde fazem sentido`() {
        fun handles(options: VariationOptions, equipment: Equipment, vararg traits: VariationTrait) = VariationForm(options.types.first(), equipment, Execution.UNILATERAL, VariationTraits.of(*traits))
            .let { options.traitOptions(it, TraitKind.HANDLE).toSet() }
        val machineOnly = setOf(VariationTrait.FIXED_HANDLE, VariationTrait.PAD)
        assertTrue(handles(rows, Equipment.CABLE).none { it in machineOnly || it == VariationTrait.ANKLE_STRAP }); assertTrue(VariationTrait.ROPE in handles(rows, Equipment.CABLE))
        assertTrue(handles(rows, Equipment.MACHINE).containsAll(machineOnly)); assertFalse(VariationTrait.ANKLE_STRAP in handles(rows, Equipment.MACHINE))
        assertTrue(VariationTrait.ANKLE_STRAP in handles(rows, Equipment.CABLE, VariationTrait.ANKLE_STRAP))
        val legs = listOf("extensao_de_joelhos", "flexao_de_joelhos", "extensao_de_quadril", "abducao_de_quadril", "aducao_de_quadril", "flexao_de_quadril", "dorsiflexao_de_tornozelo")
        legs.forEach { key -> val options = VariationOptions(NativeExercises.bases.first { it.key == key }, emptyList())
            assertEquals(key, setOf(VariationTrait.ANKLE_STRAP, VariationTrait.SINGLE_HANDLE, VariationTrait.STRAP_HANDLE), handles(options, Equipment.CABLE))
            assertEquals(key, setOf(VariationTrait.ANKLE_STRAP, VariationTrait.SINGLE_HANDLE, VariationTrait.STRAP_HANDLE) + machineOnly, handles(options, Equipment.MACHINE)) }
        // O que o próprio catálogo já usa continua entre as opções.
        NativeExercises.bases.forEach { base -> val options = VariationOptions(base, emptyList())
            base.common.forEach { common -> val form = VariationOptions.formOf(common); form.traits[TraitKind.HANDLE]?.let { assertTrue(common.nativeKey, it in options.traitOptions(form.copy(traits = VariationTraits.NONE), TraitKind.HANDLE)) } } }
    }

    /** UX-FB-59: o caso central da revisão. */
    @Test fun `remada unilateral na polia aceita manopla, pegada neutra e cotovelo rente e nao oferece triangulo`() {
        val plain = row("baixa", Equipment.CABLE, Execution.UNILATERAL)
        assertEquals("remada_baixa_unilateral_na_polia", rows.resolve(plain).catalog!!.nativeKey)
        assertEquals(listOf(TraitKind.GRIP, TraitKind.HANDLE, TraitKind.ELBOW, TraitKind.PULL, TraitKind.SUPPORT), rows.mainTraitKinds(plain))
        assertFalse("Não há abertura com uma mão", TraitKind.WIDTH in rows.traitKinds(plain))
        val handles = rows.traitOptions(plain, TraitKind.HANDLE)
        assertTrue(VariationTrait.SINGLE_HANDLE in handles); assertFalse(VariationTrait.TRIANGLE in handles); assertFalse(VariationTrait.V_BAR in handles)
        assertTrue(VariationTrait.TRIANGLE in rows.traitOptions(plain.copy(execution = Execution.BILATERAL), TraitKind.HANDLE))
        // As de uma mão só: todas num braço, nenhuma com as duas mãos na mesma polia, e de volta com duas polias.
        val oneHanded = listOf(VariationTrait.SINGLE_HANDLE, VariationTrait.SWIVEL_HANDLE, VariationTrait.STRAP_HANDLE, VariationTrait.SINGLE_ROPE)
        assertEquals(oneHanded.toSet(), handles.filter { it in oneHanded }.toSet())
        assertTrue(rows.traitOptions(plain.copy(execution = Execution.BILATERAL), TraitKind.HANDLE).none { it in oneHanded })
        assertTrue(rows.traitOptions(plain.copy(execution = Execution.BILATERAL, equipment = Equipment.CABLES), TraitKind.HANDLE).containsAll(oneHanded))
        // Quem já informou continua vendo o que informou.
        assertTrue(VariationTrait.TRIANGLE in rows.traitOptions(plain.copy(traits = VariationTraits.of(VariationTrait.TRIANGLE)), TraitKind.HANDLE))
        val central = rows.resolve(row("baixa", Equipment.CABLE, Execution.UNILATERAL, VariationTrait.NEUTRAL, VariationTrait.SINGLE_HANDLE, VariationTrait.ELBOW_TUCKED, VariationTrait.SEATED, VariationTrait.CHEST_SUPPORTED))
        assertNull(central.catalog); assertEquals(MuscleGroup.LATS, central.muscles.primary)
        assertEquals(mapOf(MuscleGroup.LATS to 100, MuscleGroup.RHOMBOIDS to 50, MuscleGroup.TRAPS_MID_LOWER to 50, MuscleGroup.REAR_DELTS to 50, MuscleGroup.BICEPS to 50,
            MuscleGroup.BRACHIALIS to 50, MuscleGroup.BRACHIORADIALIS to 50), central.muscles.factors)
        // Passar para um braço larga o triângulo e a abertura e mantém o resto.
        assertEquals(VariationTraits.of(VariationTrait.NEUTRAL), rows.withExecution(row("baixa", Equipment.CABLE, Execution.BILATERAL, VariationTrait.TRIANGLE, VariationTrait.NARROW, VariationTrait.NEUTRAL), Execution.UNILATERAL).traits)
    }

    /** UX-FB-59: quem muda a sugestão é o cotovelo informado. A orientação da mão, sozinha, só estima (UX-FB-60). */
    @Test fun `o cotovelo informado decide a participacao sugerida das remadas`() {
        val expected = mapOf(VariationTrait.ELBOW_TUCKED to listOf(100, 50, 50), VariationTrait.ELBOW_MID to listOf(100, 100, 50), VariationTrait.ELBOW_FLARED to listOf(50, 100, 100))
        listOf("sentada", "baixa", "curvada", "cavalinho_com_apoio").forEach { type -> expected.forEach { (elbow, factors) ->
            // Neutra e fechada não obriga a rente; pronada pode ser rente.
            listOf(arrayOf(), arrayOf(VariationTrait.NEUTRAL, VariationTrait.NARROW), arrayOf(VariationTrait.PRONATED), arrayOf(VariationTrait.SUPINATED)).forEach { hand ->
                assertEquals("$type $elbow", factors, back(row(type, Equipment.CABLE, Execution.BILATERAL, *hand, elbow))) }
        } }
        // Só as remadas e o desenvolvimento perguntam.
        NativeExercises.bases.filter { it.key !in setOf("remada", "desenvolvimento") && !it.isRetired }.forEach { base -> VariationOptions(base, emptyList()).let { options ->
            base.common.forEach { assertFalse(base.key, TraitKind.ELBOW in options.mainTraitKinds(VariationOptions.formOf(it).copy(traits = VariationTraits.NONE))) } } }
        // A participação ajustada numa variação com o mesmo cotovelo vale para a parecida; com outro cotovelo, vale a regra.
        val mine = MuscleParticipations(mapOf(MuscleGroup.LATS to 100, MuscleGroup.BICEPS to 25), MuscleGroup.LATS)
        val form = row("baixa", Equipment.CABLE, Execution.BILATERAL, VariationTrait.ELBOW_TUCKED)
        fun own(muscles: MuscleParticipations) = VariationOptions(rows.base, listOf(Exercise(1, "Minha", muscles, null, null, true, equipment = Equipment.CABLE, baseKey = "remada", type = form.type, traits = form.traits)))
        fun told(trait: VariationTrait) = form.copy(traits = form.traits.with(trait.kind, trait))
        assertEquals(mine, own(mine).resolve(told(VariationTrait.NEUTRAL)).muscles)
        assertEquals(rows.resolve(told(VariationTrait.ELBOW_FLARED)).muscles, own(mine).resolve(told(VariationTrait.ELBOW_FLARED)).muscles)
        // Músculo que o app já dividiu não passa adiante.
        val old = MuscleParticipations(mapOf(MuscleGroup.LATS to 100, MuscleGroup.UPPER_BACK to 50), MuscleGroup.LATS)
        assertEquals(rows.resolve(told(VariationTrait.NEUTRAL)).muscles, own(old).resolve(told(VariationTrait.NEUTRAL)).muscles)
        assertEquals("A variação gravada fica como está", old, own(old).resolve(form).muscles)
    }

    /** UX-FB-59: o tipo só esconde o que ele mesmo diz. */
    @Test fun `apoio e perguntado onde o tipo nao o diz`() {
        fun kinds(key: String) = rows.traitKinds(row(key, Equipment.MACHINE)).filter { it in setOf(TraitKind.POSITION, TraitKind.TRUNK, TraitKind.SUPPORT) }
        assertEquals(listOf(TraitKind.TRUNK, TraitKind.SUPPORT), kinds("sentada")); assertEquals(listOf(TraitKind.TRUNK, TraitKind.SUPPORT), kinds("baixa"))
        assertEquals(listOf(TraitKind.POSITION), kinds("cavalinho_com_apoio")); assertEquals(emptyList<TraitKind>(), kinds("curvada"))
        assertFalse("Com o peito apoiado é outro tipo", VariationTrait.CHEST_SUPPORTED in rows.traitOptions(row("cavalinho", Equipment.MACHINE), TraitKind.SUPPORT))
    }

    /** UX-FB-58. */
    @Test fun `pes baixos e afastados e uma variacao, diferente de so baixos e de so afastados`() {
        val press = NativeExercises.basesByKey.getValue("leg_press")
        val type = press.types.first { it.key == "45" }
        val options = VariationOptions(press, emptyList())
        fun form(vararg traits: VariationTrait) = VariationForm(type, Equipment.MACHINE, Execution.BILATERAL, VariationTraits.of(*traits))
        assertEquals(listOf(TraitKind.FEET, TraitKind.STANCE, TraitKind.DEPTH), options.mainTraitKinds(form()))
        assertEquals(listOf("leg_press_45_com_pes_baixos", "leg_press_45_com_pes_afastados"),
            listOf(form(VariationTrait.FEET_LOW), form(VariationTrait.FEET_APART)).map { options.resolve(it).catalog!!.nativeKey })
        val both = options.resolve(form(VariationTrait.FEET_LOW, VariationTrait.FEET_APART))
        assertNull(both.catalog); assertNull(both.existing)
        // A posição dos pés não muda a participação.
        assertEquals(options.resolve(form(VariationTrait.FEET_LOW)).muscles, both.muscles)
        // Altura só existe com plataforma; no sumô, a abertura já é o tipo.
        val squat = VariationOptions(NativeExercises.basesByKey.getValue("agachamento"), emptyList())
        fun kinds(key: String) = squat.mainTraitKinds(VariationForm(squat.types.first { it.key == key }, Equipment.MACHINE, Execution.BILATERAL))
        assertEquals(listOf(TraitKind.FEET, TraitKind.STANCE, TraitKind.DEPTH), kinds("hack")); assertEquals(listOf(TraitKind.STANCE, TraitKind.DEPTH), kinds("livre"))
        assertEquals(listOf(TraitKind.DEPTH), kinds("sumo"))
    }

    @Test fun `trocar tipo ou equipamento acompanha o catalogo mas nao desfaz o que a pessoa montou`() {
        val row = VariationOptions(NativeExercises.basesByKey.getValue("remada"), emptyList())
        fun type(key: String) = row.types.first { it.key == key }
        val low = VariationForm(type("baixa"), Equipment.CABLE, Execution.BILATERAL, VariationTraits.of(VariationTrait.SUPINATED))
        assertEquals(VariationTraits.of(VariationTrait.SUPINATED), row.withType(low, type("curvada")).traits)
        val mine = low.copy(traits = VariationTraits.of(VariationTrait.SEMI_PRONATED, VariationTrait.WIDE, VariationTrait.PULLEY_LOW))
        assertEquals(mine.traits, row.withType(mine, type("serrote")).traits.let { if (row.withType(mine, type("serrote")).equipment == Equipment.CABLE) it else it.with(TraitKind.PULLEY, VariationTrait.PULLEY_LOW) })
        // Sem polia não há altura dela.
        assertEquals(VariationTraits.of(VariationTrait.SEMI_PRONATED, VariationTrait.WIDE), row.withEquipment(mine, Equipment.MACHINE).traits)
        // A francesa na polia do catálogo é com corda; com halter, nada é informado.
        val triceps = VariationOptions(NativeExercises.basesByKey.getValue("extensao_de_triceps"), emptyList())
        val french = triceps.withType(VariationForm(VariationType.SINGLE, Equipment.DUMBBELL, Execution.BILATERAL), triceps.types.first { it.key == "frances" })
        assertTrue(french.traits.isEmpty)
        assertEquals("triceps_frances_com_corda_na_polia", triceps.resolve(triceps.withEquipment(french, Equipment.CABLE)).catalog!!.nativeKey)
        // A participação vem da mais parecida, sem deduzir músculo pela pegada.
        val pull = VariationOptions(NativeExercises.basesByKey.getValue("puxada_vertical"), emptyList())
        val under = pull.base.common.first { it.nativeKey == "puxada_frontal_supinada" }
        assertEquals(under.muscles, pull.resolve(VariationForm(under.type, under.equipment, Execution.BILATERAL, under.traits.with(TraitKind.WIDTH, VariationTrait.WIDE))).muscles)
    }

    @Test fun `caracteristicas vao na escolha e sobrevivem ao processo`() {
        val library = library()
        picker.open(); picker.pick(library.found("remada cavalinho com apoio"), library); fill()
        val traits = VariationTraits.of(VariationTrait.WIDE, VariationTrait.SEMI_PRONATED)
        picker.change { it.copy(traits = traits.encode()) }
        assertEquals(selection, ExercisePicker(SavedStateHandle(handle.keys().associateWith { handle.get<Any>(it) })).state.value!!.selection)
        assertEquals(traits, (picker.confirm(library, PickerRules())!!.choice as ExerciseChoice.New).draft.traits)
    }

    /** Tudo que o catálogo oferece precisa ser alcançável pelas opções comuns, sem "Outro". */
    @Test fun `toda combinacao do catalogo e alcancavel pela tela`() {
        NativeExercises.bases.filterNot { it.isRetired }.forEach { base ->
            val options = VariationOptions(base, emptyList())
            base.common.forEach { variation ->
                val execution = Execution.of(variation.isUnilateral, variation.isAlternating)
                assertTrue(variation.nativeKey, variation.type.id in options.types.map { it.id } && variation.equipment in options.equipments(VariationOptions.formOf(variation)) &&
                    execution in options.executions(VariationOptions.formOf(variation), variation.equipment))
            }
            assertEquals(base.key, base.common.size == 1, options.isSingle)
        }
    }

    @Test fun `filtro de grupo inclui variacao propria e tipo de registro limita os pais`() {
        val library = library(own(9, "martelo", Equipment.KETTLEBELL).copy(muscles = MuscleParticipations.of(MuscleGroup.CHEST)))
        fun keys(group: MuscleGroupId?, type: TrackingType? = null) = library.search("", group, MuscleHierarchy.NATIVE, type).map { it.base.key }
        assertTrue(curl.key in keys(MuscleGroup.CHEST) && curl.key in keys(MuscleGroup.BICEPS))
        assertFalse(curl.key in keys(MuscleGroup.CALVES))
        assertTrue("abdominal" in keys(null, TrackingType.TIME)); assertFalse(curl.key in keys(null, TrackingType.TIME))
        assertEquals(38, keys(null).size)
    }

    /** UX-FB-42: a lista completa reúne tudo uma vez, e os detalhes levam de uma máquina a outra e de volta. */
    @Test fun `lista completa tem todos os equipamentos e as maquinas sao uma opcao so`() {
        assertEquals(Equipment.families.toSet(), equipmentGroups.flatMap { it.second }.toSet())
        assertEquals(Equipment.families.size, equipmentGroups.sumOf { it.second.size })
        val machines = Equipment.entries.filter { it.isMachine }
        assertEquals(6, machines.size); assertTrue(machines.all { it.family == Equipment.MACHINE })
        machines.forEach { assertEquals(it, Equipment.machine(it.machineLoad, it.hasIndependentSides)) }
    }

    @Test fun `detalhes da maquina criam outra variacao e seguem a troca de tipo`() {
        val legPress = NativeExercises.basesByKey.getValue("leg_press")
        val native = legPress.common.first { it.equipment == Equipment.MACHINE }
        val type = native.type
        fun own(id: Long, equipment: Equipment) = Exercise(id, "Leg $id", MuscleParticipations.of(MuscleGroup.QUADS), null, null, true, equipment = equipment,
            baseKey = legPress.key, type = type, traits = native.traits)
        val options = VariationOptions(legPress, listOf(own(1, Equipment.MACHINE), own(2, Equipment.MACHINE_PLATES)))
        val plain = com.loggym.domain.logic.VariationForm(type, Equipment.MACHINE, Execution.BILATERAL, native.traits)
        assertEquals(1, options.equipments(plain).count { it?.isMachine == true })
        assertEquals(1L, options.resolve(plain).existing!!.id)
        assertEquals(2L, options.resolve(plain.copy(equipment = Equipment.MACHINE_PLATES)).existing!!.id)
        // Uma máquina ainda sem histórico herda a participação da máquina, e não de outro equipamento.
        val stack = options.resolve(plain.copy(equipment = Equipment.MACHINE_STACK_INDEPENDENT))
        assertNull(stack.existing); assertNull(stack.catalog); assertEquals(legPress.common.first { it.type == type && it.equipment == Equipment.MACHINE }.muscles, stack.muscles)
        // Com outro tipo que também usa máquina, os detalhes ficam; sem máquina nele, vale o equipamento comum.
        legPress.types.forEach { other ->
            val next = options.withType(plain.copy(equipment = Equipment.MACHINE_PLATES), other)
            assertEquals(if (Equipment.MACHINE in options.equipments(plain.copy(type = other))) Equipment.MACHINE_PLATES else options.equipments(plain.copy(type = other)).first(), next.equipment)
        }
    }

    @Test fun `observacao vai so com a variacao nova e sobrevive ao processo`() {
        val mine = own(9, "martelo", Equipment.KETTLEBELL)
        val library = library(mine)
        picker.open(); picker.pick(library.found("rosca martelo"), library); fill()
        picker.change { it.copy(equipment = Equipment.BAND.key, note = "pés afastados") }
        assertEquals("pés afastados", ExercisePicker(handle).state.value!!.selection!!.note)
        assertEquals("pés afastados", (picker.confirm(library, PickerRules())!!.choice as ExerciseChoice.New).draft.note)
        picker.change { it.copy(equipment = Equipment.KETTLEBELL.key, execution = Execution.BILATERAL) }
        assertEquals(ExerciseChoice.Existing(9), picker.confirm(library, PickerRules())!!.choice)
    }

    @Test fun `observacoes do pai e da variacao aparecem juntas no treino`() {
        val mine = own(9, "martelo", Equipment.KETTLEBELL)
        fun note(base: String?, variation: String?) = ExerciseLibrary(listOf(curl.copy(note = base)), listOf(mine.copy(userNote = variation))).standingNote(9)
        assertEquals("A · B", note("A", "B")); assertEquals("B", note(null, "B")); assertEquals("A", note("A", null)); assertNull(note(null, null))
        assertNull(library(mine).standingNote(null))
    }
}
