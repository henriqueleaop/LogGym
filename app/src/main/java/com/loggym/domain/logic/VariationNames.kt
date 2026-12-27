package com.loggym.domain.logic

import com.loggym.domain.model.Equipment
import com.loggym.domain.model.VariationDraft

/**
 * UX-FB-30: nome sugerido para uma combinação que o catálogo não descreve ("Rosca martelo alternada com kettlebell").
 * É gravado com a variação, como os nomes do catálogo, e pode ser editado.
 */
object VariationNames {
    fun suggest(baseName: String, draft: VariationDraft): String {
        val type = draft.type.name.orEmpty().replaceFirstChar { it.lowercase() }
        val execution = when {
            draft.isUnilateral -> "unilateral"
            draft.isAlternating -> if (isFeminine(baseName)) "alternada" else "alternado"
            else -> ""
        }
        // "Tradicional" só diferencia as opções na tela; no nome é ruído.
        return ExerciseNames.clean(listOf(baseName, type.takeUnless { it == "tradicional" }.orEmpty(), execution, equipment(draft.equipment)).joinToString(" "))
    }

    /** [name] ou "Nome (2)", "Nome (3)"… quando já existe outro igual. */
    fun unique(name: String, isTaken: (String) -> Boolean): String =
        if (!isTaken(name)) name else generateSequence(2) { it + 1 }.map { "$name ($it)" }.first { !isTaken(it) }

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
