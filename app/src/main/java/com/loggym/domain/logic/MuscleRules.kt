package com.loggym.domain.logic

import com.loggym.domain.model.Equipment
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.MuscleRule
import com.loggym.domain.model.RuleConfidence
import com.loggym.domain.model.SuggestedMuscles
import com.loggym.domain.model.VariationTraits

/**
 * UX-FB-60: participação a partir do tipo, do equipamento e das características. É a mesma conta do catálogo inteiro, que um teste
 * confere linha por linha; aqui ela vale também para uma combinação que ninguém cadastrou.
 */
object MuscleRules {
    private class Written(val value: Int, val rule: MuscleRule?)

    /**
     * [typeKey] nulo é um tipo criado pela pessoa: parte de [like], a participação da variação mais parecida, e aplica só as regras das
     * características. Sem perfil nem [like], não há o que sugerir.
     */
    fun suggest(rules: List<MuscleRule>, typeKey: String?, equipment: Equipment?, traits: VariationTraits, like: MuscleParticipations? = null): SuggestedMuscles? {
        val matching = rules.filter { it.matches(typeKey, equipment, traits) }
        val profile = matching.filter { it.isProfile }.maxByOrNull { it.priority }?.takeIf { typeKey != null }
        val written = LinkedHashMap<MuscleGroupId, Written>()
        var primary: MuscleGroupId? = null
        var primaryRule: MuscleRule? = null
        if (profile != null) {
            profile.factors.forEach { (group, factor) -> written[group] = Written(factor, profile) }
            primary = profile.primary
            primaryRule = profile
        } else {
            if (like == null) return null
            like.factors.forEach { (group, factor) -> written[group] = Written(factor, null) }
            primary = like.primary
        }
        val changes = matching.filterNot { it.isProfile }.sortedBy { it.priority }
        for ((_, same) in changes.groupBy { it.priority }) {
            // Duas regras de mesma prioridade que discordam não decidem: fica o que já valia. Os testes impedem que o catálogo tenha uma.
            val disputed = same.flatMap { it.factors.entries }.groupBy({ it.key }, { it.value }).filterValues { it.distinct().size > 1 }.keys
            for (rule in same) rule.factors.forEach { (group, factor) -> if (group !in disputed) written[group] = Written(factor, rule) }
            same.filter { it.primary != null }.distinctBy { it.primary }.singleOrNull()?.takeIf { it.primary !in disputed }?.let { primary = it.primary; primaryRule = it }
        }
        val factors = written.filterValues { it.value > 0 }.mapValues { it.value.value }
        val main = primary?.takeIf { factors[it] == MuscleParticipations.FULL } ?: factors.entries.firstOrNull { it.value == MuscleParticipations.FULL }?.key ?: return null
        val explaining = matching.filter { rule ->
            when {
                rule === profile -> primaryRule === rule
                rule.isProfile -> false
                rule.factors.isEmpty() -> true
                else -> written.values.any { it.rule === rule }
            }
        }.sortedBy { it.priority }
        // Só vale enquanto a conta final é a da regra: puxar ao peito, por exemplo, desfaz a dedução.
        val presumed = changes.filter { rule -> rule.primary == main && rule.factors.all { (group, factor) -> factors[group] == factor } }
            .flatMap { it.presumes }.filter { traits[it.kind] == null }.associateBy { it.kind }
        val asks = profile?.asks.orEmpty().filter { traits[it] == null && it !in presumed }
        val confidence = (explaining.filter { it.isProfile || it.factors.isNotEmpty() }.ifEmpty { listOfNotNull(profile) }).minOfOrNull { it.confidence }
            ?: RuleConfidence.LOW
        return SuggestedMuscles(MuscleParticipations(factors, main), explaining.map { it.reason }.distinct(), if (asks.isEmpty()) confidence else confidence.lowered, asks, presumed)
    }

    /** Regras que se contradizem na mesma combinação; vazio no catálogo publicado. */
    fun conflicts(rules: List<MuscleRule>, typeKey: String?, equipment: Equipment?, traits: VariationTraits): List<String> =
        rules.filter { !it.isProfile && it.matches(typeKey, equipment, traits) }.groupBy { it.priority }.values.filter { same ->
            same.mapNotNull { it.primary }.distinct().size > 1 ||
                same.flatMap { it.factors.entries }.groupBy({ it.key as MuscleGroup }, { it.value }).any { it.value.distinct().size > 1 }
        }.map { same -> same.joinToString(" × ") { it.id } }
}
