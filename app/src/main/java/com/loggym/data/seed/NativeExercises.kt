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
    /** Nome e grupos com que o exercício saiu até a v4: conferem backups daquela época e reproduzem os hashes publicados. */
    val published: Published? = null,
    /** UX-FB-33: fora da biblioteca, mas ainda válido onde já houver plano, treino ou personalização. */
    val isRetired: Boolean = false,
) {
    data class Published(val name: String, val muscleGroups: Set<MuscleGroup>)

    /** Como o exercício era no catálogo [version]. */
    fun asOf(version: Int): NativeExercise =
        if (version >= RENAMED_SINCE || published == null) this else copy(name = published.name, muscleGroups = published.muscleGroups)

    val primaryGroup: MuscleGroup get() = muscleGroups.first()

    /** Classificação original, com os fatores padrão. */
    val muscles: com.loggym.domain.model.MuscleParticipations
        get() = com.loggym.domain.model.MuscleParticipations.defaults(muscleGroups, primaryGroup)

    private companion object {
        const val RENAMED_SINCE = 5
    }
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
     * UX-FB-33: a v5 retira variações da biblioteca, completa nomes e classifica por subgrupos.
     */
    const val CATALOG_VERSION = 5

    private data class Family(val name: String, val mainGroup: MuscleGroup, val aliases: List<String>)

    private fun list(text: String) = text.split(';').filter { it.isNotEmpty() }
    private fun groups(text: String) = text.split(',').map(MuscleGroup::valueOf).toSet()

    private fun rows(file: String, columns: Int): List<List<String>> =
        requireNotNull(NativeExercises::class.java.getResourceAsStream("/com/loggym/data/seed/$file")) { "Catálogo ausente: $file" }
            .bufferedReader(Charsets.UTF_8).useLines { lines ->
                lines.drop(1).filter { it.isNotBlank() }
                    .map { line -> line.split('\t').also { require(it.size == columns) { "Linha inválida em $file: ${it.first()}" } } }
                    .toList()
            }

    /** Inclui os retirados: as chaves publicadas continuam válidas. */
    val all: List<NativeExercise> = run {
        val families = rows("families.tsv", 4).associate { it[0] to Family(it[1], MuscleGroup.valueOf(it[2]), list(it[3])) }
        rows("exercises.tsv", 17).sortedBy { it[11].toInt() }.map { row ->
            val family = families.getValue(row[1])
            require(family.name == row[2]) { "Família divergente: ${row[0]}" }
            NativeExercise(
                key = row[0],
                name = row[3],
                muscleGroups = groups(row[4]),
                description = row[9],
                trackingType = TrackingType.valueOf(row[5]),
                isUnilateral = row[6].toBooleanStrict(),
                catalogVersion = row[10].toInt(),
                equipment = row[12].takeIf { it.isNotEmpty() }?.let(Equipment::valueOf),
                isAlternating = row[13].toBooleanStrict(),
                catalog = ExerciseCatalogInfo(row[1], family.name, family.mainGroup, row[7].split(',').toSet(), list(row[8]), family.aliases, row[11].toInt()),
                published = row[14].takeIf { it.isNotEmpty() }?.let { NativeExercise.Published(it, groups(row[15])) },
                isRetired = row[16].toBooleanStrict(),
            )
        }
    }

    /** O que a biblioteca oferece. */
    val available: List<NativeExercise> = all.filterNot { it.isRetired }

    val byKey: Map<String, NativeExercise> = all.associateBy { it.key }
}
