package com.loggym.domain.model

/** Equipamento do exercício, gravado pela [key] estável; nulo = não informado. */
enum class Equipment(val key: String) {
    BARBELL("barbell"),
    /** Dois halteres, um em cada mão: a carga anotada é a de um deles. */
    DUMBBELLS("dumbbells"),
    /** Um único halter (pullover, goblet): a carga anotada é a total. */
    DUMBBELL("dumbbell"),
    MACHINE("machine"),
    CABLE("cable");

    companion object {
        fun fromKey(key: String?): Equipment? = entries.firstOrNull { it.key == key }
    }
}
