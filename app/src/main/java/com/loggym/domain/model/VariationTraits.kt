package com.loggym.domain.model

/**
 * UX-FB-48: o que se ajusta dentro de um mesmo movimento, na ordem em que aparece na tela. UX-FB-58: [FEET] é a altura dos pés na
 * plataforma e [STANCE], a distância entre eles; uma não diz nada sobre a outra. UX-FB-59: o mesmo vale para [POSITION], [TRUNK] e
 * [SUPPORT], e para a mão ([WIDTH], [GRIP]) e o caminho do cotovelo ([ELBOW]). UX-FB-60: as demais seguem a mesma regra: [GRASP] é
 * como a mão fecha e [HANDLE], a peça que ela segura; [BENCH] é o ângulo do banco e [TRUNK], o do tronco; [BACKREST] é o ângulo entre
 * assento e encosto, não o do trilho. Quais aparecem em cada exercício está em `bases.tsv`.
 */
enum class TraitKind(val key: String) {
    WIDTH("width"), GRIP("grip"), HANDLE("handle"), GRASP("grasp"), ELBOW("elbow"), PULL("pull"), ARM("arm"),
    POSITION("position"), TRUNK("trunk"), BENCH("bench"), SUPPORT("support"), SCAPULA("scapula"), ROTATION("rotation"), MOTION("motion"),
    FEET("feet"), STANCE("stance"), TOES("toes"), HEEL("heel"), STEP("step"), KNEE("knee"), BACKREST("backrest"),
    LOAD("load"), DEPTH("depth"), PULLEY("pulley"), ROUTE("route"), PATH("path"), RANGE("range"), ASSIST("assist");

    val options: List<VariationTrait> get() = VariationTrait.entries.filter { it.kind == this }

    /** Só existe polia, pegador trocável ou trajeto guiado em alguns equipamentos. */
    fun fits(equipment: Equipment?): Boolean = when (this) {
        PULLEY, ROUTE -> equipment.isPulley
        HANDLE -> equipment.isPulley || equipment?.isMachine == true || equipment == Equipment.LANDMINE || equipment == Equipment.BAND
        PATH -> equipment?.isMachine == true
        else -> true
    }

    private val Equipment?.isPulley get() = this == Equipment.CABLE || this == Equipment.CABLES

    /** UX-FB-61: as opções são degraus de uma medida e ficam na ordem dela, como fechada, média e aberta. As das outras são só nomes, em ordem alfabética. */
    val isScale: Boolean get() = when (this) {
        WIDTH, GRIP, ELBOW, PULL, TRUNK, BENCH, FEET, STANCE, STEP, KNEE, BACKREST, DEPTH, PULLEY -> true
        HANDLE, GRASP, ARM, POSITION, SUPPORT, SCAPULA, ROTATION, MOTION, TOES, HEEL, LOAD, ROUTE, PATH, RANGE, ASSIST -> false
    }

    companion object { fun fromKey(key: String): TraitKind? = entries.firstOrNull { it.key == key } }
}

/** As chaves são gravadas no banco e no backup: uma publicada nunca muda. */
enum class VariationTrait(val kind: TraitKind, val key: String, published: String? = null) {
    NARROW(TraitKind.WIDTH, "narrow"), MEDIUM(TraitKind.WIDTH, "medium"), WIDE(TraitKind.WIDTH, "wide"),
    PRONATED(TraitKind.GRIP, "pronated"), SEMI_PRONATED(TraitKind.GRIP, "semi_pronated"), NEUTRAL(TraitKind.GRIP, "neutral"),
    SEMI_SUPINATED(TraitKind.GRIP, "semi_supinated"), SUPINATED(TraitKind.GRIP, "supinated"),
    ROTATING(TraitKind.GRIP, "rotating"), MIXED(TraitKind.GRIP, "mixed"),
    STRAIGHT_BAR(TraitKind.HANDLE, "straight_bar"), V_BAR(TraitKind.HANDLE, "v_bar"), ROPE(TraitKind.HANDLE, "rope"),
    TRIANGLE(TraitKind.HANDLE, "triangle"), RING(TraitKind.HANDLE, "ring"),
    SINGLE_HANDLE(TraitKind.HANDLE, "single"), SWIVEL_HANDLE(TraitKind.HANDLE, "swivel"), STRAP_HANDLE(TraitKind.HANDLE, "strap"),
    LONG_BAR(TraitKind.HANDLE, "long_bar"), ANGLED_BAR(TraitKind.HANDLE, "angled_bar"), W_BAR(TraitKind.HANDLE, "w_bar"), MULTI_BAR(TraitKind.HANDLE, "multi_bar"),
    NEUTRAL_BAR(TraitKind.HANDLE, "neutral_bar"), SINGLE_ROPE(TraitKind.HANDLE, "single_rope"), HANDLE_PAIR(TraitKind.HANDLE, "pair"), CUFF(TraitKind.HANDLE, "cuff"),
    ANKLE_STRAP(TraitKind.HANDLE, "ankle_strap"), FIXED_HANDLE(TraitKind.HANDLE, "fixed"), PAD(TraitKind.HANDLE, "pad"),
    ELBOW_TUCKED(TraitKind.ELBOW, "tucked"), ELBOW_MID(TraitKind.ELBOW, "mid"), ELBOW_FLARED(TraitKind.ELBOW, "flared"),
    STANDING(TraitKind.POSITION, "standing"), SEATED(TraitKind.POSITION, "seated"), LYING(TraitKind.POSITION, "lying"),
    KNEELING(TraitKind.POSITION, "kneeling"), HALF_KNEELING(TraitKind.POSITION, "half_kneeling"), ALL_FOURS(TraitKind.POSITION, "all_fours"),
    PRONE(TraitKind.POSITION, "prone"), SIDE_LYING(TraitKind.POSITION, "side"), HANGING(TraitKind.POSITION, "hanging"),
    // "Inclinado", "Peito apoiado", "Afastados" e "Próximos" saíram em outra característica: o código publicado continua o mesmo.
    TRUNK_UPRIGHT(TraitKind.TRUNK, "upright"), INCLINED(TraitKind.TRUNK, "inclined", "position=inclined"), TRUNK_HORIZONTAL(TraitKind.TRUNK, "horizontal"),
    UNSUPPORTED(TraitKind.SUPPORT, "none"), CHEST_SUPPORTED(TraitKind.SUPPORT, "chest", "position=chest_supported"), BACK_SUPPORTED(TraitKind.SUPPORT, "back"),
    HAND_SUPPORTED(TraitKind.SUPPORT, "hand"),
    FOREARM_SUPPORTED(TraitKind.SUPPORT, "forearm"), ARM_SUPPORTED(TraitKind.SUPPORT, "arm"), KNEE_SUPPORTED(TraitKind.SUPPORT, "knee"),
    HAND_KNEE_SUPPORTED(TraitKind.SUPPORT, "hand_knee"), HIP_SUPPORTED(TraitKind.SUPPORT, "hip"), PREACHER(TraitKind.SUPPORT, "preacher"),
    FEET_HIGH(TraitKind.FEET, "high"), FEET_CENTERED(TraitKind.FEET, "centered"), FEET_LOW(TraitKind.FEET, "low"),
    FEET_CLOSE(TraitKind.STANCE, "close", "feet=close"), STANCE_HIP(TraitKind.STANCE, "hip"), STANCE_SHOULDER(TraitKind.STANCE, "shoulder"),
    FEET_APART(TraitKind.STANCE, "wide", "feet=wide"),
    PULLEY_LOW(TraitKind.PULLEY, "low"), PULLEY_HAND(TraitKind.PULLEY, "hand"), PULLEY_MID(TraitKind.PULLEY, "mid"),
    PULLEY_CHEST(TraitKind.PULLEY, "chest"), PULLEY_FACE(TraitKind.PULLEY, "face"), PULLEY_HIGH(TraitKind.PULLEY, "high"),
    GRASP_FULL(TraitKind.GRASP, "thumb"), GRASP_THUMBLESS(TraitKind.GRASP, "thumbless"), GRASP_HOOK(TraitKind.GRASP, "hook"), GRASP_STRAPS(TraitKind.GRASP, "straps"),
    PULL_HIP(TraitKind.PULL, "hip"), PULL_ABDOMEN(TraitKind.PULL, "abdomen"), PULL_CHEST(TraitKind.PULL, "chest"), PULL_FACE(TraitKind.PULL, "face"),
    ARM_FRONT(TraitKind.ARM, "front"), ARM_SIDE(TraitKind.ARM, "side"), ARM_BEHIND(TraitKind.ARM, "behind"), ARM_OVERHEAD(TraitKind.ARM, "overhead"),
    ARM_ABDUCTED(TraitKind.ARM, "abducted"),
    BENCH_DECLINE(TraitKind.BENCH, "decline"), BENCH_0(TraitKind.BENCH, "0"), BENCH_15(TraitKind.BENCH, "15"), BENCH_30(TraitKind.BENCH, "30"),
    BENCH_45(TraitKind.BENCH, "45"), BENCH_60(TraitKind.BENCH, "60"), BENCH_75(TraitKind.BENCH, "75"), BENCH_90(TraitKind.BENCH, "90"),
    SCAPULA_FREE(TraitKind.SCAPULA, "free"), SCAPULA_ACTIVE(TraitKind.SCAPULA, "active"), SCAPULA_FIXED(TraitKind.SCAPULA, "fixed"),
    ROTATION_EXTERNAL(TraitKind.ROTATION, "external"), ROTATION_NONE(TraitKind.ROTATION, "none"),
    MOTION_SPINE(TraitKind.MOTION, "spine"), MOTION_HIP(TraitKind.MOTION, "hip"),
    TOES_FORWARD(TraitKind.TOES, "forward"), TOES_OUT(TraitKind.TOES, "out"), TOES_IN(TraitKind.TOES, "in"),
    HEEL_FLAT(TraitKind.HEEL, "flat"), HEEL_RAISED(TraitKind.HEEL, "raised"),
    STEP_SHORT(TraitKind.STEP, "short"), STEP_MEDIUM(TraitKind.STEP, "medium"), STEP_LONG(TraitKind.STEP, "long"),
    KNEE_STRAIGHT(TraitKind.KNEE, "straight"), KNEE_MODERATE(TraitKind.KNEE, "moderate"), KNEE_BENT(TraitKind.KNEE, "bent"),
    BACKREST_90(TraitKind.BACKREST, "90"), BACKREST_MID(TraitKind.BACKREST, "mid"), BACKREST_RECLINED(TraitKind.BACKREST, "reclined"),
    LOAD_HIGH_BAR(TraitKind.LOAD, "high_bar"), LOAD_LOW_BAR(TraitKind.LOAD, "low_bar"), LOAD_FRONT(TraitKind.LOAD, "front"), LOAD_BEHIND(TraitKind.LOAD, "behind"),
    LOAD_SIDES(TraitKind.LOAD, "sides"), LOAD_SAME_SIDE(TraitKind.LOAD, "same_side"), LOAD_OPPOSITE(TraitKind.LOAD, "opposite"), LOAD_OVERHEAD(TraitKind.LOAD, "overhead"),
    LOAD_HIP(TraitKind.LOAD, "hip"),
    DEPTH_PARTIAL(TraitKind.DEPTH, "partial"), DEPTH_PARALLEL(TraitKind.DEPTH, "parallel"), DEPTH_DEEP(TraitKind.DEPTH, "deep"),
    ROUTE_FRONT(TraitKind.ROUTE, "front"), ROUTE_BEHIND(TraitKind.ROUTE, "behind"), ROUTE_CROSS(TraitKind.ROUTE, "cross"), ROUTE_SAME(TraitKind.ROUTE, "same"),
    ROUTE_LEGS(TraitKind.ROUTE, "legs"),
    PATH_CONVERGING(TraitKind.PATH, "converging"), PATH_DIVERGING(TraitKind.PATH, "diverging"), PATH_STRAIGHT(TraitKind.PATH, "straight"),
    RANGE_FULL(TraitKind.RANGE, "full"), RANGE_LENGTHENED(TraitKind.RANGE, "lengthened"), RANGE_MIDDLE(TraitKind.RANGE, "middle"), RANGE_SHORTENED(TraitKind.RANGE, "shortened"),
    RANGE_ISOMETRIC(TraitKind.RANGE, "isometric"),
    ASSIST_MACHINE(TraitKind.ASSIST, "machine"), ASSIST_BAND(TraitKind.ASSIST, "band"), ASSIST_PARTNER(TraitKind.ASSIST, "partner");

    /** Pede as duas mãos: não é oferecido num exercício de um braço. */
    val isTwoHanded: Boolean get() = this == TRIANGLE || this == V_BAR || this == LONG_BAR || this == ANGLED_BAR || this == W_BAR ||
        this == MULTI_BAR || this == NEUTRAL_BAR || this == HANDLE_PAIR || this == MIXED

    /** Pede uma mão só: não é oferecido num exercício dos dois braços juntos numa polia só. */
    val isOneHanded: Boolean get() = this == SINGLE_HANDLE || this == SWIVEL_HANDLE || this == STRAP_HANDLE || this == SINGLE_ROPE

    val code: String = published ?: "${kind.key}=$key"

    companion object { fun fromCode(code: String): VariationTrait? = entries.firstOrNull { it.code == code } }
}

/**
 * UX-FB-48: características informadas de uma variação, no máximo uma de cada tipo. Um tipo ausente é "não informado", que
 * é diferente de qualquer opção: o app nunca supõe a pegada.
 */
@ConsistentCopyVisibility
data class VariationTraits private constructor(private val byKind: Map<TraitKind, VariationTrait>) {
    val all: List<VariationTrait> get() = TraitKind.entries.mapNotNull(byKind::get)
    val isEmpty: Boolean get() = byKind.isEmpty()

    operator fun get(kind: TraitKind): VariationTrait? = byKind[kind]
    operator fun contains(trait: VariationTrait): Boolean = byKind[trait.kind] == trait

    /** [trait] nulo volta a "não informado". */
    fun with(kind: TraitKind, trait: VariationTrait?): VariationTraits {
        require(trait == null || trait.kind == kind) { "Característica de outro tipo" }
        return VariationTraits(if (trait == null) byKind - kind else byKind + (kind to trait))
    }

    /** Sem o que não existe neste equipamento. */
    fun fitting(equipment: Equipment?) = VariationTraits(byKind.filterKeys { it.fits(equipment) })

    /** Ao passar para um braço de cada vez: não há distância entre as mãos, e o pegador de duas mãos fica por informar. */
    fun forOneArm(): VariationTraits = VariationTraits(byKind.filter { (kind, trait) ->
        kind != TraitKind.WIDTH && !trait.isTwoHanded && trait != VariationTrait.STRAIGHT_BAR
    })

    /** Quantas são iguais, menos as que divergem; escolhe a variação mais parecida. */
    fun likeness(other: VariationTraits): Int = TraitKind.entries.sumOf { kind ->
        val mine = byKind[kind]; val theirs = other.byKind[kind]
        if (mine == null && theirs == null) 0 else if (mine == theirs) 2 else -1
    }

    /** Forma única de gravação: `grip=semi_pronated,width=wide`, em ordem alfabética. */
    fun encode(): String = byKind.values.map { it.code }.sorted().joinToString(",")

    override fun toString() = encode()

    companion object {
        val NONE = VariationTraits(emptyMap())

        fun of(vararg traits: VariationTrait) = VariationTraits(traits.associateBy { it.kind }.also { require(it.size == traits.size) { "Duas características do mesmo tipo" } })

        /** Nulo quando o texto não é exatamente o que [encode] grava. */
        fun parse(text: String): VariationTraits? {
            if (text.isEmpty()) return NONE
            val traits = text.split(',').map { VariationTrait.fromCode(it) ?: return null }
            return VariationTraits(traits.associateBy { it.kind }).takeIf { it.encode() == text }
        }

        /** Para o que o próprio app gravou. */
        fun decode(text: String): VariationTraits = requireNotNull(parse(text)) { "Características inválidas: $text" }
    }
}
