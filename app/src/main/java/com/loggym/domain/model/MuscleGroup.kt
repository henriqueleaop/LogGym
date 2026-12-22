package com.loggym.domain.model

/**
 * Identidade de um grupo muscular (UX-FB-22). A [key] é gravada no banco e no backup e nunca muda; o nome exibido é
 * outra coisa e pode ser alterado nos grupos personalizados.
 */
sealed interface MuscleGroupId {
    val key: String

    companion object {
        /** Ordem estável de gravação: nativos na ordem da lista, depois personalizados pela chave. */
        val order: Comparator<MuscleGroupId> = compareBy({ (it as? MuscleGroup)?.ordinal ?: Int.MAX_VALUE }, { it.key })

        /** Nulo quando a chave não tem forma válida; não garante que o grupo personalizado exista. */
        fun parse(key: String): MuscleGroupId? = MuscleGroup.fromKey(key) ?: CustomMuscleGroupId.parse(key)
    }
}

/**
 * Grupos nativos (RF-130), usados também pelo catálogo e pelos seus hashes publicados.
 * O rótulo exibido vem dos recursos de texto da UI.
 */
enum class MuscleGroup(override val key: String) : MuscleGroupId {
    CHEST("chest"),
    BACK("back"),
    TRAPS("traps"),
    SHOULDERS("shoulders"),
    BICEPS("biceps"),
    TRICEPS("triceps"),
    FOREARMS("forearms"),
    ABS("abs"),
    QUADS("quads"),
    HAMSTRINGS("hamstrings"),
    GLUTES("glutes"),
    CALVES("calves"),
    ADDUCTORS("adductors"),
    ABDUCTORS("abductors"),
    ;

    companion object {
        fun fromKey(key: String): MuscleGroup? = entries.firstOrNull { it.key == key }
    }
}

/** Grupo criado pelo usuário: `custom:<uuid>`, opaco, para que renomear nunca mude a identidade. */
@ConsistentCopyVisibility
data class CustomMuscleGroupId private constructor(override val key: String) : MuscleGroupId {
    companion object {
        private const val PREFIX = "custom:"

        fun new() = CustomMuscleGroupId(PREFIX + java.util.UUID.randomUUID())

        fun parse(key: String): CustomMuscleGroupId? = key.removePrefix(PREFIX).takeIf { it != key }
            ?.takeIf { id -> runCatching { java.util.UUID.fromString(id).toString() == id }.getOrDefault(false) }
            ?.let { CustomMuscleGroupId(key) }
    }
}

/** Cadastro de um grupo personalizado. Arquivado sai das novas associações e continua valendo onde já é usado. */
data class CustomMuscleGroup(val id: CustomMuscleGroupId, val name: String, val isArchived: Boolean = false)
