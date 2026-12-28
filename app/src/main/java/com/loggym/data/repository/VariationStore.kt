package com.loggym.data.repository

import com.loggym.data.local.LogGymDatabase
import com.loggym.data.local.entity.ExerciseEntity
import com.loggym.data.seed.NativeExercise
import com.loggym.data.seed.NativeExercises
import com.loggym.domain.logic.ExerciseNames
import com.loggym.domain.logic.VariationNames
import com.loggym.domain.model.CustomMuscleGroupId
import com.loggym.domain.model.ExerciseChoice
import com.loggym.domain.model.InputRules
import com.loggym.domain.model.VariationDraft
import com.loggym.domain.model.VariationKey

/** RF-133: sem espaços nas pontas; em branco é nenhuma observação. */
internal fun String?.userNote(): String? = this?.trim()?.ifEmpty { null }.also { note ->
    require(note == null || note.length <= InputRules.USER_NOTE_MAX_LENGTH) {
        "A observação tem no máximo ${InputRules.USER_NOTE_MAX_LENGTH} caracteres (RF-133)."
    }
}

/**
 * UX-FB-30: encontra ou cria a variação escolhida. Deve ser usado dentro da transação de quem a coloca no plano, no treino
 * ou na biblioteca: se a operação falhar, não sobra variação solta. Uma combinação que já existe é sempre reaproveitada,
 * com o cadastro e o histórico dela.
 */
internal class VariationStore(private val database: LogGymDatabase) {
    private val exercises = database.exerciseDao()

    suspend fun resolve(choice: ExerciseChoice): ExerciseEntity? {
        val found = when (choice) {
            is ExerciseChoice.Existing -> exercises.getById(choice.exerciseId) ?: return null
            is ExerciseChoice.New -> find(choice.draft.combination)
                ?: return insert(choice.draft, choice.saveToLibrary)
        }
        // Escolher sem salvar não tira da biblioteca o que já estava lá.
        return if (choice.saveToLibrary && !found.inLibrary) found.copy(inLibrary = true).also { exercises.update(it) } else found
    }

    suspend fun find(key: VariationKey): ExerciseEntity? = exercises.getByBase(key.baseKey).firstOrNull { it.combination == key }

    /** O nativo pela chave estável, gravado agora se ainda não estava no banco. */
    suspend fun native(key: String, inLibrary: Boolean): ExerciseEntity {
        val native = requireNotNull(NativeExercises.byKey[key]) { "Nativo desconhecido: $key" }
        val row = exercises.getByNativeKeys(listOf(key)).firstOrNull() ?: find(native.combination)
            ?: return insertNative(native, inLibrary)
        return if (inLibrary && !row.inLibrary) row.copy(inLibrary = true).also { exercises.update(it) } else row
    }

    /** Nativo do catálogo com esta combinação, se ainda não tiver virado linha. */
    suspend fun availableNative(key: VariationKey): NativeExercise? = NativeExercises.byCombination[key]
        ?.takeIf { !it.isRetired && exercises.getByNativeKeys(listOf(it.key)).isEmpty() }

    suspend fun insertNative(native: NativeExercise, inLibrary: Boolean, note: String? = null): ExerciseEntity = save(ExerciseEntity(
        name = uniqueName(native.name), muscleGroups = native.muscles.factors, description = native.description, isCustom = false,
        nativeKey = native.key, trackingType = native.trackingType, isUnilateral = native.isUnilateral, equipment = native.equipment,
        isAlternating = native.isAlternating, primaryGroup = native.primaryGroup, baseKey = native.catalog.parentKey,
        variationKey = native.catalog.type.key, inLibrary = inLibrary, userNote = note, traits = native.traits))

    suspend fun baseName(key: String): String? = NativeExercises.basesByKey[key]?.name ?: exercises.getCustomBase(key)?.name

    private suspend fun insert(draft: VariationDraft, inLibrary: Boolean): ExerciseEntity {
        val baseName = requireNotNull(baseName(draft.baseKey)) { "Exercício pai inexistente" }
        val type = draft.type
        require(if (type.key != null) NativeExercises.typeName(draft.baseKey, type.key) != null
            else type.name == null || type.name.isNotEmpty() && type.name == ExerciseNames.clean(type.name)) { "Tipo de variação inválido" }
        val groups = draft.muscles.groups.filterIsInstance<CustomMuscleGroupId>()
        if (groups.isNotEmpty()) {
            val active = database.muscleGroupDao().getAll().filterNot { it.isArchived }.mapTo(HashSet()) { it.key }
            require(groups.all { it.key in active }) { "Grupo muscular indisponível" }
        }
        val native = availableNative(draft.combination)?.takeIf { it.trackingType == draft.trackingType && it.muscles == draft.muscles }
        val note = draft.note.userNote()
        if (native != null) return insertNative(native, inLibrary, note)
        return save(ExerciseEntity(name = uniqueName(VariationNames.suggest(baseName, draft)), muscleGroups = draft.muscles.factors,
            description = draft.description?.trim()?.ifEmpty { null }, isCustom = true, nativeKey = null, trackingType = draft.trackingType,
            isUnilateral = draft.isUnilateral, equipment = draft.equipment, isAlternating = draft.isAlternating,
            primaryGroup = draft.muscles.primary, baseKey = draft.baseKey, variationKey = type.key,
            variationName = type.name.takeIf { type.key == null }, inLibrary = inLibrary, userNote = note, traits = draft.traits))
    }

    private suspend fun save(exercise: ExerciseEntity) = exercise.copy(id = exercises.insert(exercise))

    private suspend fun uniqueName(name: String): String {
        val taken = exercises.getAll().mapTo(HashSet()) { ExerciseNames.comparisonKey(it.name) }
        return VariationNames.unique(name) { ExerciseNames.comparisonKey(it) in taken }
    }
}
