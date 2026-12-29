package com.loggym.domain.logic

import com.loggym.domain.model.Equipment
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationDraft
import com.loggym.domain.model.VariationTrait
import com.loggym.domain.model.VariationTraits

/**
 * UX-FB-30: nome sugerido para uma combinação que o catálogo não descreve ("Rosca martelo alternada com kettlebell").
 * É gravado com a variação, como os nomes do catálogo, e pode ser editado.
 */
object VariationNames {
    fun suggest(baseName: String, draft: VariationDraft): String {
        val feminine = isFeminine(baseName)
        val execution = when {
            draft.isUnilateral -> "unilateral"
            draft.isAlternating -> if (feminine) "alternada" else "alternado"
            else -> ""
        }
        return ExerciseNames.clean(listOf(title(baseName, draft.type.name), execution, traits(draft.traits, feminine), equipment(draft.equipment, draft.traits)).joinToString(" "))
    }

    /** Nome sem características, equipamento nem execução. "Tradicional" só diferencia as opções na tela; no nome é ruído. */
    fun title(baseName: String, typeName: String?): String = ExerciseNames.clean(
        "$baseName " + typeName.orEmpty().replaceFirstChar { it.lowercase() }.takeUnless { it == "tradicional" }.orEmpty())

    /** Verdadeiro para o que [suggest] e [unique] deram, e não para o que a pessoa escreveu. */
    fun isSuggested(name: String, baseName: String, draft: VariationDraft): Boolean = suggest(baseName, draft).let { suggested ->
        name == suggested || name.startsWith("$suggested (") && name.removePrefix("$suggested (").removeSuffix(")").toIntOrNull() != null
    }

    /** [name] ou "Nome (2)", "Nome (3)"… quando já existe outro igual. */
    fun unique(name: String, isTaken: (String) -> Boolean): String =
        if (!isTaken(name)) name else generateSequence(2) { it + 1 }.map { "$name ($it)" }.first { !isTaken(it) }

    private fun traits(traits: VariationTraits, feminine: Boolean): String {
        val grip = listOfNotNull(traits[TraitKind.WIDTH], traits[TraitKind.GRIP]).joinToString(" e ") { word(it, feminine) }
        val feet = listOfNotNull(traits[TraitKind.FEET], traits[TraitKind.STANCE]).joinToString(" e ") { word(it, feminine) }
        return listOfNotNull(traits[TraitKind.POSITION]?.let { word(it, feminine) }, traits[TraitKind.TRUNK]?.let { word(it, feminine) },
            traits[TraitKind.SUPPORT]?.let { word(it, feminine) }, grip.ifEmpty { null }?.let { "com pegada $it" }, traits[TraitKind.ELBOW]?.let { "com cotovelo " + word(it, feminine) },
            traits[TraitKind.HANDLE]?.let { "com " + word(it, feminine) }, feet.ifEmpty { null }?.let { "com pés $it" }).joinToString(" ")
    }

    private fun word(trait: VariationTrait, feminine: Boolean): String = when (trait) {
        VariationTrait.NARROW -> "fechada"
        VariationTrait.MEDIUM -> "média"
        VariationTrait.WIDE -> "aberta"
        VariationTrait.PRONATED -> "pronada"
        VariationTrait.SEMI_PRONATED -> "semipronada"
        VariationTrait.NEUTRAL -> "neutra"
        VariationTrait.SEMI_SUPINATED -> "semissupinada"
        VariationTrait.SUPINATED -> "supinada"
        VariationTrait.STRAIGHT_BAR -> "barra reta"
        VariationTrait.V_BAR -> "barra V"
        VariationTrait.ROPE -> "corda"
        VariationTrait.TRIANGLE -> "triângulo"
        VariationTrait.RING -> "argola"
        VariationTrait.SINGLE_HANDLE -> "manopla individual"
        VariationTrait.SWIVEL_HANDLE -> "manopla giratória"
        VariationTrait.STRAP_HANDLE -> "alça de nylon"
        VariationTrait.ELBOW_TUCKED -> "rente ao corpo"
        VariationTrait.ELBOW_MID -> "intermediário"
        VariationTrait.ELBOW_FLARED -> "aberto"
        VariationTrait.STANDING -> "em pé"
        VariationTrait.SEATED -> if (feminine) "sentada" else "sentado"
        VariationTrait.LYING -> if (feminine) "deitada" else "deitado"
        VariationTrait.INCLINED -> if (feminine) "inclinada" else "inclinado"
        VariationTrait.TRUNK_UPRIGHT -> "com tronco ereto"
        VariationTrait.TRUNK_HORIZONTAL -> "com tronco na horizontal"
        VariationTrait.UNSUPPORTED -> "sem apoio"
        VariationTrait.CHEST_SUPPORTED -> "com peito apoiado"
        VariationTrait.BACK_SUPPORTED -> "com costas apoiadas"
        VariationTrait.HAND_SUPPORTED -> "com mão apoiada"
        VariationTrait.FEET_CENTERED -> "centralizados"
        VariationTrait.FEET_HIGH -> "altos"
        VariationTrait.FEET_LOW -> "baixos"
        VariationTrait.FEET_CLOSE -> "próximos"
        VariationTrait.STANCE_HIP -> "na largura do quadril"
        VariationTrait.STANCE_SHOULDER -> "na largura dos ombros"
        VariationTrait.FEET_APART -> "afastados"
        VariationTrait.PULLEY_HIGH -> "alta"
        VariationTrait.PULLEY_MID -> "média"
        VariationTrait.PULLEY_LOW -> "baixa"
    }

    private fun equipment(equipment: Equipment?, traits: VariationTraits): String {
        val height = traits[TraitKind.PULLEY]?.let { word(it, feminine = true) }
        return when {
            height == null -> equipment(equipment)
            equipment == Equipment.CABLES -> "em duas polias ${height}s"
            equipment == Equipment.CABLE -> "na polia $height"
            else -> (equipment(equipment) + " com polia $height").trim()
        }
    }

    private fun equipment(equipment: Equipment?): String = when (equipment) {
        null, Equipment.BODYWEIGHT -> ""
        Equipment.BARBELL -> "com barra"
        Equipment.DUMBBELLS -> "com halteres"
        Equipment.DUMBBELL -> "com halter"
        Equipment.MACHINE -> "na máquina"
        Equipment.MACHINE_STACK -> "na máquina de placas"
        Equipment.MACHINE_PLATES -> "na máquina de anilhas"
        Equipment.MACHINE_INDEPENDENT -> "na máquina com lados independentes"
        Equipment.MACHINE_STACK_INDEPENDENT -> "na máquina de placas com lados independentes"
        Equipment.MACHINE_PLATES_INDEPENDENT -> "na máquina de anilhas com lados independentes"
        Equipment.CABLE -> "na polia"
        Equipment.CABLES -> "em duas polias"
        Equipment.SMITH -> "no Smith"
        Equipment.EZ_BAR -> "com barra W"
        Equipment.KETTLEBELL -> "com kettlebell"
        Equipment.BAND -> "com elástico"
        Equipment.PLATE -> "com peso extra"
        Equipment.ANKLE_WEIGHT -> "com caneleira"
    }

    private fun isFeminine(name: String): Boolean = name.substringBefore(' ').let { it.endsWith("a") || it.endsWith("ão") }
}
