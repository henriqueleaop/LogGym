package com.loggym.domain.logic

import com.loggym.domain.model.CatalogVariation
import com.loggym.domain.model.Equipment
import com.loggym.domain.model.Exercise
import com.loggym.domain.model.ExerciseBase
import com.loggym.domain.model.ExerciseCatalogInfo
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.VariationKey
import com.loggym.domain.model.TraitKind
import com.loggym.domain.model.VariationTrait

/**
 * UX-FB-33: busca de exercícios, usada pela biblioteca, pelo plano, pelo treino e pelo histórico.
 *
 * Compara pelo começo das palavras, nunca pelo meio, e exige todos os termos. A ordem é a da melhor correspondência:
 * nome ou apelido exato, começo do nome, todos os termos no nome, todos em um apelido e, por fim, a combinação com
 * família, equipamento, posição e pegada. No empate, a ordem do catálogo traz antes os exercícios mais comuns. Só quando nada é encontrado aceita um erro de digitação por termo.
 */
object ExerciseSearch {

    /** Palavra já sem acento, com o radical que iguala plural e gênero ("halteres" e "halter", "inclinada" e "inclinado"). */
    class Word(val text: String) {
        val stem: String = stemOf(text)

        /** [this] é o que foi digitado, talvez ainda incompleto. */
        fun matches(other: Word) = other.text.startsWith(text) || other.stem == stem

        private fun stemOf(word: String): String {
            var s = word
            if (s.length > 3 && s.endsWith("s") && !s.endsWith("ss")) s = if (s.endsWith("res")) s.dropLast(2) else s.dropLast(1)
            return if (s.length > 3 && (s.endsWith("a") || s.endsWith("o"))) s.dropLast(1) else s
        }
    }

    /** Um nome ou apelido pesquisável. */
    class Phrase(text: String) {
        val words: List<Word> = wordsOf(text)
        val joined: String = words.joinToString("") { it.text }

        /** Também encontra termos escritos juntos: "deadbug" em "Dead bug". */
        fun has(term: Word): Boolean = words.any(term::matches) || (term.text.length >= MIN_JOINED &&
            words.indices.any { i -> words.drop(i).joinToString("") { it.text }.startsWith(term.text) })

        fun isExactly(query: List<Word>): Boolean = joined == query.joinToString("") { it.text } ||
            (words.size == query.size && words.indices.all { words[it].stem == query[it].stem })

        fun startsWith(query: List<Word>): Boolean = joined.startsWith(query.joinToString("") { it.text }) ||
            (query.size <= words.size && query.indices.all { query[it].matches(words[it]) })
    }

    /** Vocabulário revisado de equipamento e execução. As palavras valem inteiras ou a partir de 4 letras digitadas. */
    private class Trait(words: String, private vararg val tags: String, private val equipment: Set<Equipment> = emptySet(),
        private val also: (Exercise) -> Boolean = { false }) {
        private val words = words.split(' ').map(::Word)
        fun named(term: Word) = words.any { it.stem == term.stem || (term.text.length >= 4 && it.text.startsWith(term.text)) }
        fun describes(exercise: Exercise) = also(exercise) || exercise.equipment in equipment ||
            exercise.catalog?.tags?.any { it in tags } == true
    }

    private val inclines = setOf(VariationTrait.BENCH_15, VariationTrait.BENCH_30, VariationTrait.BENCH_45, VariationTrait.BENCH_60, VariationTrait.BENCH_75)

    private val traits = listOf(
        Trait("halter dumbbell", "halter", equipment = setOf(Equipment.DUMBBELL, Equipment.DUMBBELLS)),
        Trait("barra barbell", "barra", "barra_w", "barra_reta", equipment = setOf(Equipment.BARBELL, Equipment.EZ_BAR),
            also = { VariationTrait.STRAIGHT_BAR in it.traits || VariationTrait.V_BAR in it.traits }),
        Trait("polia cabo cable pulley", "polia", equipment = setOf(Equipment.CABLE, Equipment.CABLES)),
        Trait("maquina machine aparelho", "maquina", equipment = Equipment.entries.filterTo(HashSet()) { it.isMachine }),
        Trait("smith", "smith", equipment = setOf(Equipment.SMITH)),
        Trait("kettlebell", "kettlebell", equipment = setOf(Equipment.KETTLEBELL)),
        Trait("elastico band banded borracha", "elastico", "miniband", equipment = setOf(Equipment.BAND)),
        Trait("anilha plate", "anilha", equipment = setOf(Equipment.PLATE)),
        Trait("corda rope", "corda", also = { VariationTrait.ROPE in it.traits }),
        Trait("caneleira tornozeleira ankle", "caneleira", "tornozeleira", equipment = setOf(Equipment.ANKLE_WEIGHT)),
        Trait("pesocorporal bodyweight", "peso_corporal", equipment = setOf(Equipment.BODYWEIGHT)),
        Trait("landmine", "landmine", equipment = setOf(Equipment.LANDMINE)),
        Trait("trapbar hexagonal hexbar", equipment = setOf(Equipment.TRAP_BAR)),
        Trait("multipegada multigrip football", equipment = setOf(Equipment.MULTI_GRIP_BAR), also = { VariationTrait.MULTI_BAR in it.traits }),
        Trait("safety safetybar", equipment = setOf(Equipment.SAFETY_BAR)),
        Trait("suspensao trx suspension", equipment = setOf(Equipment.SUSPENSION)),
        Trait("banco bench", "banco", "banco_scott", "banco_romano"),
        Trait("scott preacher", "banco_scott", also = { VariationTrait.PREACHER in it.traits }),
        Trait("unilateral singlearm onearm singleleg oneleg", also = { it.isUnilateral }),
        Trait("alternado alternating", "alternado", also = { it.isAlternating }),
        Trait("inclinado incline", "inclinado", also = { VariationTrait.INCLINED in it.traits || it.traits[TraitKind.BENCH] in inclines }),
        Trait("declinado decline", "declinado", also = { VariationTrait.BENCH_DECLINE in it.traits }),
        Trait("sentado seated", "sentado", also = { VariationTrait.SEATED in it.traits }),
        Trait("empe pe standing", "em_pe", also = { VariationTrait.STANDING in it.traits }),
        Trait("deitado lying", "deitado", also = { VariationTrait.LYING in it.traits || VariationTrait.PRONE in it.traits || VariationTrait.SIDE_LYING in it.traits }),
        Trait("ajoelhado kneeling", "ajoelhado", also = { VariationTrait.KNEELING in it.traits || VariationTrait.HALF_KNEELING in it.traits }),
        Trait("curvado bent", "curvado", also = { VariationTrait.TRUNK_HORIZONTAL in it.traits }),
        Trait("supinado underhand", "pegada_supinada", also = { VariationTrait.SUPINATED in it.traits }),
        Trait("pronado overhand", "pegada_pronada", also = { VariationTrait.PRONATED in it.traits }),
        Trait("neutro neutral", "pegada_neutra", also = { VariationTrait.NEUTRAL in it.traits }),
        Trait("aberto wide", "pegada_aberta", also = { VariationTrait.WIDE in it.traits || VariationTrait.ELBOW_FLARED in it.traits }),
        Trait("fechado close narrow", "pegada_fechada", also = { VariationTrait.NARROW in it.traits }),
        Trait("semipronado", also = { VariationTrait.SEMI_PRONATED in it.traits }),
        Trait("semissupinado semisupinado", also = { VariationTrait.SEMI_SUPINATED in it.traits }),
        Trait("triangulo", also = { VariationTrait.TRIANGLE in it.traits }),
        Trait("v", also = { VariationTrait.V_BAR in it.traits }),
        Trait("argola", also = { VariationTrait.RING in it.traits }),
        Trait("apoiado apoio", also = { exercise -> exercise.traits[TraitKind.SUPPORT].let { it != null && it != VariationTrait.UNSUPPORTED } }),
        // Num braço só na polia, sem pegador informado, a manopla é uma escolha possível; o triângulo, não.
        Trait("manopla estribo dhandle", also = { exercise -> exercise.traits[TraitKind.HANDLE].let { handle ->
            if (handle == null) exercise.isUnilateral && exercise.equipment == Equipment.CABLE else handle == VariationTrait.SINGLE_HANDLE || handle == VariationTrait.SWIVEL_HANDLE } }),
        Trait("alca nylon", also = { VariationTrait.STRAP_HANDLE in it.traits }),
        Trait("tornozeleira", also = { VariationTrait.ANKLE_STRAP in it.traits }),
        Trait("punho cuff", also = { VariationTrait.CUFF in it.traits }),
        Trait("misto mixed", also = { VariationTrait.MIXED in it.traits }),
        Trait("giratorio rotating", also = { VariationTrait.ROTATING in it.traits || VariationTrait.SWIVEL_HANDLE in it.traits }),
        Trait("gancho hook", also = { VariationTrait.GRASP_HOOK in it.traits }),
        Trait("strap straps", also = { VariationTrait.GRASP_STRAPS in it.traits }),
        Trait("falso thumbless", also = { VariationTrait.GRASP_THUMBLESS in it.traits }),
        Trait("escapular", also = { VariationTrait.SCAPULA_ACTIVE in it.traits }),
        Trait("graviton assistido assisted", also = { it.traits[TraitKind.ASSIST] != null }),
        Trait("profundo deep", also = { VariationTrait.DEPTH_DEEP in it.traits }),
        Trait("goblet frontal front", also = { VariationTrait.LOAD_FRONT in it.traits }),
        Trait("convergente converging", also = { VariationTrait.PATH_CONVERGING in it.traits }),
        Trait("parcial partial", also = { it.traits[TraitKind.RANGE].let { range -> range != null && range != VariationTrait.RANGE_FULL && range != VariationTrait.RANGE_ISOMETRIC } }),
        Trait("rente", also = { VariationTrait.ELBOW_TUCKED in it.traits }),
        Trait("intermediario", also = { VariationTrait.ELBOW_MID in it.traits }),
        Trait("alto", also = { VariationTrait.PULLEY_HIGH in it.traits || VariationTrait.FEET_HIGH in it.traits }),
        Trait("medio", also = { VariationTrait.PULLEY_MID in it.traits || VariationTrait.MEDIUM in it.traits }),
        Trait("baixo", also = { VariationTrait.PULLEY_LOW in it.traits || VariationTrait.FEET_LOW in it.traits }),
        Trait("afastado", also = { VariationTrait.FEET_APART in it.traits }),
        Trait("proximo junto", also = { VariationTrait.FEET_CLOSE in it.traits }),
        Trait("isometrico isometric", "isometrico", also = { VariationTrait.RANGE_ISOMETRIC in it.traits }),
    )

    /** Expressões de duas palavras que equivalem a uma do vocabulário. */
    private val expressions = listOf("singlearm", "onearm", "singleleg", "oneleg", "pesocorporal", "dhandle", "trapbar", "hexbar", "safetybar", "multigrip").associateWith { it } +
        // A manopla tipo D, por outros nomes.
        listOf("manoplad", "manoplaindividual", "pegadorcrossover", "crossoverpegador", "singlehandle").associateWith { "dhandle" }
    private val connectives = setOf("a", "o", "as", "os", "e", "de", "da", "do", "das", "dos", "em", "na", "no", "nas", "nos",
        "com", "para", "por", "the", "with", "on", "and")
    private val separators = Regex("[^a-z0-9]+")
    private const val MIN_JOINED = 5
    private const val MIN_TYPO = 5
    private const val MISS = Int.MAX_VALUE

    fun wordsOf(text: String): List<Word> {
        val all = ExerciseNames.searchKey(text).replace(standing, "empe").replace("'", "").replace("’", "").split(separators).filter { it.isNotEmpty() }
        return all.filterNot { it in connectives }.ifEmpty { all }.map(::Word)
    }

    /** Os exercícios encontrados, do mais ao menos compatível. Sem texto, devolve a lista como veio. */
    fun search(exercises: List<Exercise>, query: String): List<Exercise> {
        val terms = joinExpressions(wordsOf(query))
        if (terms.isEmpty()) return exercises
        val exact = ranked(exercises, terms, typos = false)
        return exact.ifEmpty { if (terms.any { it.text.length >= MIN_TYPO }) ranked(exercises, terms, typos = true) else exact }
    }

    /** Exercício pai encontrado; [variation] é a combinação que o texto descreve, quando ele diz mais que o nome do pai. */
    data class BaseMatch(val base: ExerciseBase, val variation: VariationKey? = null)

    /**
     * UX-FB-30: a mesma busca, com os resultados reunidos por exercício pai. "Rosca" traz o pai; "rosca martelo" ou "mesa
     * flexora" trazem o pai com a variação já apontada. [exercises] são as variações gravadas, inclusive as do usuário.
     */
    fun bases(bases: List<ExerciseBase>, exercises: List<Exercise>, query: String): List<BaseMatch> {
        val own = exercises.groupBy { it.baseKey }
        val offered = bases.filter { !it.isRetired || it.key in own }
        if (wordsOf(query).isEmpty()) return offered.map { BaseMatch(it) }
        val matches = ArrayList<BaseMatch>()
        val candidates = offered.flatMap { base ->
            val itself = Exercise(0, base.name, MuscleParticipations.NONE, null, null, isCustom = base.isCustom,
                catalog = ExerciseCatalogInfo(base.key, base.name, MuscleGroup.CHEST, emptySet(), base.aliases))
            listOf(itself to BaseMatch(base)) + own[base.key].orEmpty().map { it to BaseMatch(base, it.combination) } +
                base.common.map { it.toExercise(base.key) to BaseMatch(base, VariationKey(base.key, it.type.id, it.equipment, it.isUnilateral, it.isAlternating, it.traits)) }
        }.mapIndexed { i, (exercise, match) -> matches += match; exercise.copy(id = i.toLong()) }
        return search(candidates, query).map { matches[it.id.toInt()] }.groupBy { it.base.key }.values
            .map { found -> found.firstOrNull { it.variation == null } ?: found.first() }
    }

    private fun CatalogVariation.toExercise(baseKey: String) = Exercise(0, name, muscles, null, null, isCustom = false, trackingType = trackingType,
        isUnilateral = isUnilateral, equipment = equipment, isAlternating = isAlternating, catalog = info, baseKey = baseKey, type = type, traits = traits)

    /** "em pé" é uma palavra só: sem isso, o "em" se perderia entre as de ligação. */
    private val standing = Regex("\\bem pe\\b")

    private fun joinExpressions(terms: List<Word>): List<Word> = buildList {
        var i = 0
        while (i < terms.size) {
            val known = terms.getOrNull(i + 1)?.let { expressions[terms[i].text + it.text] }
            if (known != null) { add(Word(known)); i += 2 } else add(terms[i++])
        }
    }

    private fun ranked(exercises: List<Exercise>, terms: List<Word>, typos: Boolean): List<Exercise> {
        class Hit(val exercise: Exercise, val rank: Int)
        return exercises.mapNotNull { exercise ->
            val name = Phrase(exercise.name)
            rank(exercise, name, terms, typos).takeIf { it != MISS }?.let { Hit(exercise, it) }
        }.sortedWith(compareBy<Hit> { it.rank }.thenBy { it.exercise.catalog?.order ?: 0 }.thenBy(alphabetical()) { it.exercise.name })
            .map { it.exercise }
    }

    private fun rank(exercise: Exercise, name: Phrase, terms: List<Word>, typos: Boolean): Int {
        val aliases = exercise.catalog?.aliasPhrases.orEmpty()
        val family = exercise.catalog?.familyPhrases.orEmpty()
        fun Phrase.finds(i: Int) = has(terms[i]) ||
            // "cross over" encontra "Crossover": o par digitado separado vale como uma palavra só.
            listOf(i - 1, i).any { first -> first >= 0 && first + 1 < terms.size && Word(terms[first].text + terms[first + 1].text).let { pair ->
                pair.text.length >= MIN_JOINED && words.any { it.text.startsWith(pair.text) } } } ||
            (typos && terms[i].text.length >= MIN_TYPO && words.any { it.text.length >= MIN_TYPO && oneTypo(terms[i].text, it.text) })
        fun Phrase.findsAll() = terms.indices.all { finds(it) }
        fun combined(alias: Phrase?) = terms.indices.all { i -> name.finds(i) || alias?.finds(i) == true || family.any { it.finds(i) } ||
            traits.any { it.named(terms[i]) && it.describes(exercise) } }
        return when {
            name.isExactly(terms) || aliases.any { it.isExactly(terms) } -> 0
            name.startsWith(terms) -> 1
            name.findsAll() -> 2
            aliases.any { it.findsAll() } -> 3
            combined(null) || aliases.any(::combined) -> 4
            else -> MISS
        }
    }

    /** Uma letra trocada, a mais, a menos ou duas vizinhas invertidas; a primeira precisa estar certa. */
    internal fun oneTypo(a: String, b: String): Boolean {
        if (a[0] != b[0] || kotlin.math.abs(a.length - b.length) > 1) return false
        val i = a.commonPrefixWith(b).length
        val restA = a.drop(i); val restB = b.drop(i)
        return restA.drop(1) == restB.drop(1) || restA.drop(1) == restB || restA == restB.drop(1) ||
            (restA.length >= 2 && restB.length >= 2 && restA[0] == restB[1] && restA[1] == restB[0] && restA.drop(2) == restB.drop(2))
    }
}
