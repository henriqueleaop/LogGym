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
    fun suggest(baseName: String, draft: VariationDraft, title: String = title(baseName, draft.type.name)): String {
        val feminine = isFeminine(baseName)
        val execution = when {
            draft.isUnilateral -> "unilateral"
            draft.isAlternating -> if (feminine) "alternada" else "alternado"
            else -> ""
        }
        return ExerciseNames.clean(listOf(title, execution, traits(draft.traits, feminine),
            // "Levantamento terra com trap bar" já diz a barra.
            equipment(draft.equipment, draft.traits).takeUnless { draft.equipment == Equipment.TRAP_BAR && draft.type.name.equals("Trap bar", ignoreCase = true) }.orEmpty()).joinToString(" "))
    }

    /** Nome sem características, equipamento nem execução. "Tradicional" só diferencia as opções na tela; no nome é ruído. */
    fun title(baseName: String, typeName: String?): String = ExerciseNames.clean(
        "$baseName " + typeName.orEmpty().replaceFirstChar { it.lowercase() }.takeUnless { it == "tradicional" }.orEmpty())

    /** Verdadeiro para o que [suggest] e [unique] deram, e não para o que a pessoa escreveu. */
    fun isSuggested(name: String, baseName: String, draft: VariationDraft): Boolean = isUnique(name, suggest(baseName, draft))

    /** [name] é [suggested] ou o que [unique] fez dele. */
    fun isUnique(name: String, suggested: String): Boolean =
        name == suggested || name.startsWith("$suggested (") && name.removePrefix("$suggested (").removeSuffix(")").toIntOrNull() != null

    /** [name] ou "Nome (2)", "Nome (3)"… quando já existe outro igual. */
    fun unique(name: String, isTaken: (String) -> Boolean): String =
        if (!isTaken(name)) name else generateSequence(2) { it + 1 }.map { "$name ($it)" }.first { !isTaken(it) }

    private fun traits(traits: VariationTraits, feminine: Boolean): String {
        val grip = listOfNotNull(traits[TraitKind.WIDTH], traits[TraitKind.GRIP]).joinToString(" e ") { word(it, feminine) }
        val feet = listOfNotNull(traits[TraitKind.FEET], traits[TraitKind.STANCE]).joinToString(" e ") { word(it, feminine) }
        return listOfNotNull(traits[TraitKind.POSITION]?.let { word(it, feminine) }, traits[TraitKind.TRUNK]?.let { word(it, feminine) },
            traits[TraitKind.SUPPORT]?.let { word(it, feminine) }, grip.ifEmpty { null }?.let { "com pegada $it" }, traits[TraitKind.ELBOW]?.let { "com cotovelo " + word(it, feminine) },
            traits[TraitKind.HANDLE]?.let { "com " + word(it, feminine) }, feet.ifEmpty { null }?.let { "com pés $it" })
            .plus(phrases.mapNotNull { traits[it] }.map { word(it, feminine) }).joinToString(" ")
    }

    /** As que já trazem a frase inteira: "com banco a 45°". A polia vai com o equipamento. */
    private val phrases = TraitKind.entries - setOf(TraitKind.WIDTH, TraitKind.GRIP, TraitKind.HANDLE, TraitKind.ELBOW, TraitKind.POSITION, TraitKind.TRUNK,
        TraitKind.SUPPORT, TraitKind.FEET, TraitKind.STANCE, TraitKind.PULLEY)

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
        VariationTrait.ROTATING -> "giratória"
        VariationTrait.MIXED -> "mista"
        VariationTrait.LONG_BAR -> "barra longa reta"
        VariationTrait.ANGLED_BAR -> "barra longa angulada"
        VariationTrait.W_BAR -> "barra W"
        VariationTrait.MULTI_BAR -> "barra multipegadas"
        VariationTrait.NEUTRAL_BAR -> "barra neutra aberta"
        VariationTrait.SINGLE_ROPE -> "corda simples"
        VariationTrait.HANDLE_PAIR -> "par de manoplas"
        VariationTrait.CUFF -> "braçadeira"
        VariationTrait.ANKLE_STRAP -> "tornozeleira"
        VariationTrait.FIXED_HANDLE -> "pegador fixo"
        VariationTrait.PAD -> "apoio almofadado"
        VariationTrait.KNEELING -> if (feminine) "ajoelhada" else "ajoelhado"
        VariationTrait.HALF_KNEELING -> if (feminine) "meio ajoelhada" else "meio ajoelhado"
        VariationTrait.ALL_FOURS -> "em quatro apoios"
        VariationTrait.PRONE -> "de bruços"
        VariationTrait.SIDE_LYING -> "de lado"
        VariationTrait.HANGING -> "em suspensão"
        VariationTrait.FOREARM_SUPPORTED -> "com antebraço apoiado"
        VariationTrait.ARM_SUPPORTED -> "com braço apoiado"
        VariationTrait.KNEE_SUPPORTED -> "com joelho apoiado"
        VariationTrait.HAND_KNEE_SUPPORTED -> "com mão e joelho apoiados"
        VariationTrait.HIP_SUPPORTED -> "com quadril apoiado"
        VariationTrait.PREACHER -> "no banco Scott"
        VariationTrait.PULLEY_HAND -> "na altura da mão"
        VariationTrait.PULLEY_CHEST -> "na altura do peito"
        VariationTrait.PULLEY_FACE -> "na altura do rosto"
        VariationTrait.GRASP_FULL -> "com polegar em volta"
        VariationTrait.GRASP_THUMBLESS -> "sem polegar"
        VariationTrait.GRASP_HOOK -> "com pegada gancho"
        VariationTrait.GRASP_STRAPS -> "com straps"
        VariationTrait.PULL_HIP -> "puxando ao quadril"
        VariationTrait.PULL_ABDOMEN -> "puxando ao abdômen"
        VariationTrait.PULL_CHEST -> "puxando ao peito"
        VariationTrait.PULL_FACE -> "puxando ao rosto"
        VariationTrait.ARM_FRONT -> "com braço à frente"
        VariationTrait.ARM_SIDE -> "com braço ao lado"
        VariationTrait.ARM_BEHIND -> "com braço atrás"
        VariationTrait.ARM_OVERHEAD -> "com braço acima da cabeça"
        VariationTrait.ARM_ABDUCTED -> "com braço aberto para o lado"
        VariationTrait.BENCH_DECLINE -> "com banco declinado"
        VariationTrait.BENCH_0 -> "com banco a 0°"
        VariationTrait.BENCH_15 -> "com banco a 15°"
        VariationTrait.BENCH_30 -> "com banco a 30°"
        VariationTrait.BENCH_45 -> "com banco a 45°"
        VariationTrait.BENCH_60 -> "com banco a 60°"
        VariationTrait.BENCH_75 -> "com banco a 75°"
        VariationTrait.BENCH_90 -> "com banco a 90°"
        VariationTrait.SCAPULA_FREE -> "com escápulas livres"
        VariationTrait.SCAPULA_ACTIVE -> "com escápulas até o fim"
        VariationTrait.SCAPULA_FIXED -> "com escápulas paradas"
        VariationTrait.ROTATION_EXTERNAL -> "com rotação externa"
        VariationTrait.ROTATION_NONE -> "sem rotação"
        VariationTrait.MOTION_SPINE -> "dobrando a coluna"
        VariationTrait.MOTION_HIP -> "movendo só o quadril"
        VariationTrait.TOES_FORWARD -> "com pontas para a frente"
        VariationTrait.TOES_OUT -> "com pontas para fora"
        VariationTrait.TOES_IN -> "com pontas para dentro"
        VariationTrait.HEEL_FLAT -> "com calcanhares no chão"
        VariationTrait.HEEL_RAISED -> "com calcanhares elevados"
        VariationTrait.STEP_SHORT -> "com passada curta"
        VariationTrait.STEP_MEDIUM -> "com passada média"
        VariationTrait.STEP_LONG -> "com passada longa"
        VariationTrait.KNEE_STRAIGHT -> "com joelhos quase estendidos"
        VariationTrait.KNEE_MODERATE -> "com joelhos pouco dobrados"
        VariationTrait.KNEE_BENT -> "com joelhos dobrados"
        VariationTrait.BACKREST_90 -> "com encosto reto"
        VariationTrait.BACKREST_MID -> "com encosto intermediário"
        VariationTrait.BACKREST_RECLINED -> "com encosto reclinado"
        VariationTrait.LOAD_HIGH_BAR -> "com barra alta nas costas"
        VariationTrait.LOAD_LOW_BAR -> "com barra baixa nas costas"
        VariationTrait.LOAD_FRONT -> "com carga à frente"
        VariationTrait.LOAD_BEHIND -> "com carga atrás do corpo"
        VariationTrait.LOAD_SIDES -> "com carga ao lado do corpo"
        VariationTrait.LOAD_SAME_SIDE -> "com carga no lado que trabalha"
        VariationTrait.LOAD_OPPOSITE -> "com carga no lado oposto"
        VariationTrait.LOAD_OVERHEAD -> "com carga acima da cabeça"
        VariationTrait.LOAD_HIP -> "com carga no quadril"
        VariationTrait.DEPTH_PARTIAL -> "até acima da paralela"
        VariationTrait.DEPTH_PARALLEL -> "até a paralela"
        VariationTrait.DEPTH_DEEP -> "até abaixo da paralela"
        VariationTrait.ROUTE_FRONT -> "com cabo à frente do corpo"
        VariationTrait.ROUTE_BEHIND -> "com cabo atrás do corpo"
        VariationTrait.ROUTE_CROSS -> "com cabo cruzando o corpo"
        VariationTrait.ROUTE_SAME -> "com cabo do mesmo lado"
        VariationTrait.ROUTE_LEGS -> "com cabo entre as pernas"
        VariationTrait.PATH_CONVERGING -> "com trajeto convergente"
        VariationTrait.PATH_DIVERGING -> "com trajeto divergente"
        VariationTrait.PATH_STRAIGHT -> "com trajeto reto"
        VariationTrait.RANGE_FULL -> "com amplitude completa"
        VariationTrait.RANGE_LENGTHENED -> "com parcial alongada"
        VariationTrait.RANGE_MIDDLE -> "com parcial no meio"
        VariationTrait.RANGE_SHORTENED -> "com parcial encurtada"
        VariationTrait.RANGE_ISOMETRIC -> "em isometria"
        VariationTrait.ASSIST_MACHINE -> "com ajuda da máquina"
        VariationTrait.ASSIST_BAND -> "com ajuda do elástico"
        VariationTrait.ASSIST_PARTNER -> "com ajuda de outra pessoa"
    }

    private fun equipment(equipment: Equipment?, traits: VariationTraits): String {
        val height = traits[TraitKind.PULLEY]?.let { word(it, feminine = true) }
        return when {
            height == null -> equipment(equipment)
            equipment == Equipment.CABLES -> "em duas polias " + if (' ' in height) height else "${height}s"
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
        Equipment.TRAP_BAR -> "com barra hexagonal"
        Equipment.MULTI_GRIP_BAR -> "com barra multipegadas"
        Equipment.SAFETY_BAR -> "com barra safety"
        Equipment.LANDMINE -> "no landmine"
        Equipment.SUSPENSION -> "em argolas ou fita"
    }

    private fun isFeminine(name: String): Boolean = name.substringBefore(' ').let { it.endsWith("a") || it.endsWith("ão") }
}
