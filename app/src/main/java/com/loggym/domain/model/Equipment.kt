package com.loggym.domain.model

/** Carga da máquina: pilha de placas com pino ou anilhas colocadas à mão. */
enum class MachineLoad { STACK, PLATES }

/** Equipamento do exercício, gravado pela [key] estável; nulo = não informado. */
enum class Equipment(val key: String) {
    BARBELL("barbell"),
    /** Dois halteres, um em cada mão: a carga anotada é a de um deles. */
    DUMBBELLS("dumbbells"),
    /** Um único halter (pullover, goblet): a carga anotada é a total. */
    DUMBBELL("dumbbell"),
    /** Sem detalhes informados. */
    MACHINE("machine"),
    /** Os detalhes da máquina fazem parte da identidade: 40 kg de placas e 40 kg de anilhas são progressões diferentes. */
    MACHINE_STACK("machine_stack"),
    MACHINE_PLATES("machine_plates"),
    /** Um braço para cada lado: a carga anotada é a de um deles. */
    MACHINE_INDEPENDENT("machine_independent"),
    MACHINE_STACK_INDEPENDENT("machine_stack_independent"),
    MACHINE_PLATES_INDEPENDENT("machine_plates_independent"),
    /** Uma polia (barra, corda, triângulo ou uma alça): a carga anotada é a total. */
    CABLE("cable"),
    /** Duas polias independentes, um cabo em cada mão (crossover): a carga anotada é a de uma delas. */
    CABLES("cables"),
    /** UX-FB-30: distinguem variações que tinham o mesmo equipamento ou nenhum; a carga anotada é sempre a total. */
    SMITH("smith"),
    EZ_BAR("ez_bar"),
    KETTLEBELL("kettlebell"),
    BAND("band"),
    /** Anilha, colete ou cinto. */
    PLATE("plate"),
    ANKLE_WEIGHT("ankle_weight"),
    BODYWEIGHT("bodyweight"),
    /** UX-FB-60: a carga anotada é a total, como nas outras barras. */
    TRAP_BAR("trap_bar"),
    MULTI_GRIP_BAR("multi_grip_bar"),
    SAFETY_BAR("safety_bar"),
    /** Barra presa ao chão por uma ponta. */
    LANDMINE("landmine"),
    /** Argolas ou fita: o peso é o do corpo. */
    SUSPENSION("suspension");

    /** A carga anotada é a de um dos dois lados, trabalhados ao mesmo tempo. */
    val isPaired: Boolean get() = this == DUMBBELLS || this == CABLES || hasIndependentSides

    val isMachine: Boolean get() = this == MACHINE || machineLoad != null || hasIndependentSides

    /** Como a carga é montada; nulo quando não informado ou quando não é máquina. */
    val machineLoad: MachineLoad? get() = when (this) {
        MACHINE_STACK, MACHINE_STACK_INDEPENDENT -> MachineLoad.STACK
        MACHINE_PLATES, MACHINE_PLATES_INDEPENDENT -> MachineLoad.PLATES
        else -> null
    }

    val hasIndependentSides: Boolean get() = this == MACHINE_INDEPENDENT || this == MACHINE_STACK_INDEPENDENT || this == MACHINE_PLATES_INDEPENDENT

    /** O que a lista de equipamentos mostra: as máquinas são uma opção só, com os detalhes escolhidos depois. */
    val family: Equipment get() = if (isMachine) MACHINE else this

    companion object {
        /** Opções da lista de equipamentos. */
        val families: List<Equipment> = entries.filter { it.family == it }

        fun machine(load: MachineLoad?, independentSides: Boolean): Equipment = when (load) {
            null -> if (independentSides) MACHINE_INDEPENDENT else MACHINE
            MachineLoad.STACK -> if (independentSides) MACHINE_STACK_INDEPENDENT else MACHINE_STACK
            MachineLoad.PLATES -> if (independentSides) MACHINE_PLATES_INDEPENDENT else MACHINE_PLATES
        }

        fun fromKey(key: String?): Equipment? = entries.firstOrNull { it.key == key }
    }
}
