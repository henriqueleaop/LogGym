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
 * Grupos nativos (RF-130), usados também pelo catálogo e pelos seus hashes publicados. Quem tem [parent] é subgrupo
 * (UX-FB-34) e fica logo depois do principal: a ordem relativa dos que já existem nunca muda, porque entra nos hashes.
 * O rótulo exibido vem dos recursos de texto da UI.
 */
enum class MuscleGroup(override val key: String, val parent: MuscleGroup? = null) : MuscleGroupId {
    CHEST("chest"),
    CHEST_UPPER("chest_upper", CHEST),
    CHEST_MID_LOWER("chest_mid_lower", CHEST),
    BACK("back"),
    LATS("lats", BACK),
    /** UX-FB-60: maior e menor juntos. */
    RHOMBOIDS("rhomboids", BACK),
    /** Fora das escolhas desde a UX-FB-60: juntava romboides e trapézio, que já têm lugar próprio. Continua onde a pessoa já marcou. */
    UPPER_BACK("upper_back", BACK),
    LOWER_BACK("lower_back", BACK),
    TRAPS("traps"),
    TRAPS_UPPER("traps_upper", TRAPS),
    TRAPS_MID_LOWER("traps_mid_lower", TRAPS),
    SHOULDERS("shoulders"),
    FRONT_DELTS("front_delts", SHOULDERS),
    SIDE_DELTS("side_delts", SHOULDERS),
    REAR_DELTS("rear_delts", SHOULDERS),
    /** Manguito que gira o braço para fora: infraespinal e redondo menor. */
    EXTERNAL_ROTATORS("external_rotators", SHOULDERS),
    /** Manguito que gira o braço para dentro. */
    SUBSCAPULARIS("subscapularis", SHOULDERS),
    /** Fora das escolhas desde a UX-FB-60: juntava músculos de ações opostas. */
    ROTATOR_CUFF("rotator_cuff", SHOULDERS),
    /** UX-FB-60: leva a escápula à frente; não é peito nem ombro. */
    SERRATUS("serratus"),
    BICEPS("biceps"),
    BICEPS_LONG("biceps_long", BICEPS),
    BICEPS_SHORT("biceps_short", BICEPS),
    /** UX-FB-56: fora de Bíceps, para a rosca martelo não contar uma série inteira de bíceps. */
    BRACHIALIS("brachialis"),
    TRICEPS("triceps"),
    TRICEPS_LONG("triceps_long", TRICEPS),
    TRICEPS_LATERAL_MEDIAL("triceps_lateral_medial", TRICEPS),
    FOREARMS("forearms"),
    FOREARM_FLEXORS("forearm_flexors", FOREARMS),
    FOREARM_EXTENSORS("forearm_extensors", FOREARMS),
    /** Dobra o cotovelo nas pegadas neutra e pronada; até o catálogo v11 estava com os extensores. */
    BRACHIORADIALIS("brachioradialis", FOREARMS),
    PRONATORS("pronators", FOREARMS),
    SUPINATOR("supinator", FOREARMS),
    ABS("abs"),
    RECTUS_ABDOMINIS("rectus_abdominis", ABS),
    OBLIQUES("obliques", ABS),
    DEEP_CORE("deep_core", ABS),
    /** UX-FB-60: iliopsoas. O reto femoral também dobra o quadril, mas conta só no quadríceps. */
    HIP_FLEXORS("hip_flexors"),
    QUADS("quads"),
    RECTUS_FEMORIS("rectus_femoris", QUADS),
    VASTI("vasti", QUADS),
    HAMSTRINGS("hamstrings"),
    /** Semitendíneo, semimembranáceo e cabeça longa do bíceps femoral: cruzam o quadril e o joelho. */
    HAMSTRINGS_BIARTICULAR("hamstrings_biarticular", HAMSTRINGS),
    /** Só dobra o joelho: não trabalha em stiff nem em romeno. */
    BICEPS_FEMORIS_SHORT("biceps_femoris_short", HAMSTRINGS),
    GLUTES("glutes"),
    GLUTE_MAX("glute_max", GLUTES),
    GLUTE_MED_MIN("glute_med_min", GLUTES),
    CALVES("calves"),
    GASTROCNEMIUS("gastrocnemius", CALVES),
    SOLEUS("soleus", CALVES),
    /** UX-FB-56: fora de Panturrilhas, porque faz o movimento contrário. */
    TIBIALIS("tibialis"),
    ADDUCTORS("adductors"),
    /** Também estende o quadril, por isso trabalha em agachamento e leg press. */
    ADDUCTOR_MAGNUS("adductor_magnus", ADDUCTORS),
    ADDUCTORS_OTHER("adductors_other", ADDUCTORS),
    /** Fora das escolhas desde a UX-FB-56: é o mesmo trabalho de [GLUTE_MED_MIN]. Continua onde a pessoa já marcou. */
    ABDUCTORS("abductors"),
    ;

    companion object {
        /** Continuam valendo onde já foram marcados, mas não aparecem nas escolhas. */
        val legacy: Set<MuscleGroup> = setOf(UPPER_BACK, ROTATOR_CUFF, ABDUCTORS)

        /** Os que podem ser marcados. */
        val offered: List<MuscleGroup> = entries - legacy

        /** Grupos principais que podem ser marcados. */
        val roots: List<MuscleGroup> = offered.filter { it.parent == null }

        /**
         * Os 14 grupos de sempre, cujos nomes o app nunca deixou repetir. Os que vieram depois podem ter o nome de um
         * grupo que a pessoa já tinha criado, e um backup dela precisa continuar valendo.
         */
        val original: List<MuscleGroup> = listOf(CHEST, BACK, TRAPS, SHOULDERS, BICEPS, TRICEPS, FOREARMS, ABS, QUADS, HAMSTRINGS, GLUTES, CALVES, ADDUCTORS, ABDUCTORS)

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
data class CustomMuscleGroup(val id: CustomMuscleGroupId, val name: String, val isArchived: Boolean = false,
    /** UX-FB-34: grupo principal de que este é subgrupo; nulo = é um grupo principal. */
    val parent: MuscleGroupId? = null)
