package com.loggym.domain.model

/**
 * UX-FB-48: o que se ajusta dentro de um mesmo movimento, na ordem em que aparece na tela. UX-FB-58: [FEET] é a altura dos pés na
 * plataforma e [STANCE], a distância entre eles; uma não diz nada sobre a outra. UX-FB-59: o mesmo vale para [POSITION], [TRUNK] e
 * [SUPPORT], e para a mão ([WIDTH], [GRIP]) e o caminho do cotovelo ([ELBOW]).
 */
enum class TraitKind(val key: String) {
    WIDTH("width"), GRIP("grip"), HANDLE("handle"), ELBOW("elbow"), POSITION("position"), TRUNK("trunk"), SUPPORT("support"),
    FEET("feet"), STANCE("stance"), PULLEY("pulley");

    val options: List<VariationTrait> get() = VariationTrait.entries.filter { it.kind == this }

    /** Só existe polia, ou pegador trocável, em alguns equipamentos. */
    fun fits(equipment: Equipment?): Boolean = when (this) {
        PULLEY -> equipment.isPulley
        HANDLE -> equipment.isPulley || equipment?.isMachine == true
        else -> true
    }

    private val Equipment?.isPulley get() = this == Equipment.CABLE || this == Equipment.CABLES

    /** UX-FB-61: as opções são degraus de uma medida e ficam na ordem dela, como fechada, média e aberta. As das outras são só nomes, em ordem alfabética. */
    val isScale: Boolean get() = when (this) {
        WIDTH, GRIP, ELBOW, TRUNK, FEET, STANCE, PULLEY -> true
        HANDLE, POSITION, SUPPORT -> false
    }

    companion object { fun fromKey(key: String): TraitKind? = entries.firstOrNull { it.key == key } }
}

/** As chaves são gravadas no banco e no backup: uma publicada nunca muda. */
enum class VariationTrait(val kind: TraitKind, val key: String, published: String? = null) {
    NARROW(TraitKind.WIDTH, "narrow"), MEDIUM(TraitKind.WIDTH, "medium"), WIDE(TraitKind.WIDTH, "wide"),
    PRONATED(TraitKind.GRIP, "pronated"), SEMI_PRONATED(TraitKind.GRIP, "semi_pronated"), NEUTRAL(TraitKind.GRIP, "neutral"),
    SEMI_SUPINATED(TraitKind.GRIP, "semi_supinated"), SUPINATED(TraitKind.GRIP, "supinated"),
    STRAIGHT_BAR(TraitKind.HANDLE, "straight_bar"), V_BAR(TraitKind.HANDLE, "v_bar"), ROPE(TraitKind.HANDLE, "rope"),
    TRIANGLE(TraitKind.HANDLE, "triangle"), RING(TraitKind.HANDLE, "ring"),
    SINGLE_HANDLE(TraitKind.HANDLE, "single"), SWIVEL_HANDLE(TraitKind.HANDLE, "swivel"), STRAP_HANDLE(TraitKind.HANDLE, "strap"),
    ELBOW_TUCKED(TraitKind.ELBOW, "tucked"), ELBOW_MID(TraitKind.ELBOW, "mid"), ELBOW_FLARED(TraitKind.ELBOW, "flared"),
    STANDING(TraitKind.POSITION, "standing"), SEATED(TraitKind.POSITION, "seated"), LYING(TraitKind.POSITION, "lying"),
    // "Inclinado", "Peito apoiado", "Afastados" e "Próximos" saíram em outra característica: o código publicado continua o mesmo.
    TRUNK_UPRIGHT(TraitKind.TRUNK, "upright"), INCLINED(TraitKind.TRUNK, "inclined", "position=inclined"), TRUNK_HORIZONTAL(TraitKind.TRUNK, "horizontal"),
    UNSUPPORTED(TraitKind.SUPPORT, "none"), CHEST_SUPPORTED(TraitKind.SUPPORT, "chest", "position=chest_supported"), BACK_SUPPORTED(TraitKind.SUPPORT, "back"),
    HAND_SUPPORTED(TraitKind.SUPPORT, "hand"),
    FEET_HIGH(TraitKind.FEET, "high"), FEET_CENTERED(TraitKind.FEET, "centered"), FEET_LOW(TraitKind.FEET, "low"),
    FEET_CLOSE(TraitKind.STANCE, "close", "feet=close"), STANCE_HIP(TraitKind.STANCE, "hip"), STANCE_SHOULDER(TraitKind.STANCE, "shoulder"),
    FEET_APART(TraitKind.STANCE, "wide", "feet=wide"),
    PULLEY_HIGH(TraitKind.PULLEY, "high"), PULLEY_MID(TraitKind.PULLEY, "mid"), PULLEY_LOW(TraitKind.PULLEY, "low");

    /** Pede as duas mãos: não é oferecido num exercício de um braço. */
    val isTwoHanded: Boolean get() = this == TRIANGLE || this == V_BAR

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
    fun forOneArm(): VariationTraits = with(TraitKind.WIDTH, null).let { traits ->
        if (traits[TraitKind.HANDLE].let { it != null && (it.isTwoHanded || it == VariationTrait.STRAIGHT_BAR) }) traits.with(TraitKind.HANDLE, null) else traits
    }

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
