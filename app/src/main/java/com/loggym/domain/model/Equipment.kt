package com.loggym.domain.model

/** Equipamento do exercício, gravado pela [key] estável; nulo = não informado. */
enum class Equipment(val key: String) {
    BARBELL("barbell"),
    /** Dois halteres, um em cada mão: a carga anotada é a de um deles. */
    DUMBBELLS("dumbbells"),
    /** Um único halter (pullover, goblet): a carga anotada é a total. */
    DUMBBELL("dumbbell"),
    MACHINE("machine"),
    /** Uma polia (barra, corda, triângulo ou uma alça): a carga anotada é a total. */
    CABLE("cable"),
    /** Duas polias independentes, um cabo em cada mão (crossover): a carga anotada é a de uma delas. */
    CABLES("cables");

    /** A carga anotada é a de um dos dois lados, trabalhados ao mesmo tempo. */
    val isPaired: Boolean get() = this == DUMBBELLS || this == CABLES

    companion object {
        fun fromKey(key: String?): Equipment? = entries.firstOrNull { it.key == key }
    }
}
