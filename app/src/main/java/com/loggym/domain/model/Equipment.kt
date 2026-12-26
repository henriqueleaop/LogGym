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
    CABLES("cables"),
    /** UX-FB-30: distinguem variações que tinham o mesmo equipamento ou nenhum; a carga anotada é sempre a total. */
    SMITH("smith"),
    EZ_BAR("ez_bar"),
    KETTLEBELL("kettlebell"),
    BAND("band"),
    /** Anilha, colete ou cinto. */
    PLATE("plate"),
    ANKLE_WEIGHT("ankle_weight"),
    BODYWEIGHT("bodyweight");

    /** A carga anotada é a de um dos dois lados, trabalhados ao mesmo tempo. */
    val isPaired: Boolean get() = this == DUMBBELLS || this == CABLES

    companion object {
        fun fromKey(key: String?): Equipment? = entries.firstOrNull { it.key == key }
    }
}
