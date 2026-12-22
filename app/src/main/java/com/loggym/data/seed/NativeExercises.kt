package com.loggym.data.seed

import com.loggym.domain.model.Equipment
import com.loggym.domain.model.ExerciseCatalogInfo
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.TrackingType

data class NativeExercise(
    val key: String,
    val name: String,
    /** Em ordem de relevância: o primeiro é o principal da variação. */
    val muscleGroups: Set<MuscleGroup>,
    val description: String,
    val trackingType: TrackingType,
    /** S16: um lado por vez. */
    val isUnilateral: Boolean,
    /** Versão do catálogo em que o exercício entrou (1 = catálogo original). Nunca muda após publicada. */
    val catalogVersion: Int,
    val equipment: Equipment?,
    val isAlternating: Boolean,
    val catalog: ExerciseCatalogInfo,
) {
    val primaryGroup: MuscleGroup get() = muscleGroups.first()

    /** Classificação original, com os fatores padrão. */
    val muscles: com.loggym.domain.model.MuscleParticipations
        get() = com.loggym.domain.model.MuscleParticipations.defaults(muscleGroups, primaryGroup)
}

/**
 * Biblioteca nativa: uma linha por variação em `exercises.tsv` e uma por exercício pai em `families.tsv`.
 * As chaves são estáveis e referenciadas pelos templates; uma chave publicada nunca muda (RF-148).
 * A ordem de publicação (`catalog_order`) preserva os hashes dos catálogos anteriores.
 */
object NativeExercises {

    /**
     * S16: versão vigente do catálogo; um backup de catálogo mais novo pede atualização do app.
     * 0.8.1: a v4 não tem exercícios novos, só separa "duas polias" de "polia" no equipamento.
     */
    const val CATALOG_VERSION = 4

    private data class Family(val name: String, val mainGroup: MuscleGroup)

    private fun rows(file: String, columns: Int): List<List<String>> =
        requireNotNull(NativeExercises::class.java.getResourceAsStream("/com/loggym/data/seed/$file")) { "Catálogo ausente: $file" }
            .bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.drop(1).filter { it.isNotBlank() }
                    .map { line -> line.split('\t').also { require(it.size == columns) { "Linha inválida em $file: ${it.first()}" } } }
                    .toList()
            }

    val all: List<NativeExercise> = run {
        val families = rows("families.tsv", 3).associate { it[0] to Family(it[1], MuscleGroup.valueOf(it[2])) }
        rows("exercises.tsv", 14).sortedBy { it[11].toInt() }.map { row ->
            val family = families.getValue(row[1])
            require(family.name == row[2]) { "Família divergente: ${row[0]}" }
            NativeExercise(
                key = row[0],
                name = row[3],
                muscleGroups = row[4].split(',').map(MuscleGroup::valueOf).toSet(),
                description = row[9],
                trackingType = TrackingType.valueOf(row[5]),
                isUnilateral = row[6].toBooleanStrict(),
                catalogVersion = row[10].toInt(),
                equipment = row[12].takeIf { it.isNotEmpty() }?.let(Equipment::valueOf),
                isAlternating = row[13].toBooleanStrict(),
                catalog = ExerciseCatalogInfo(row[1], family.name, family.mainGroup, row[7].split(',').toSet(), row[8].split(';')),
            )
        }
    }

    val byKey: Map<String, NativeExercise> = all.associateBy { it.key }
}
