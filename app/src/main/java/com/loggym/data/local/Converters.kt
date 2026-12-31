package com.loggym.data.local

import androidx.room.TypeConverter
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleGroupId
import com.loggym.domain.model.MuscleParticipations
import com.loggym.domain.model.NativeField
import java.time.Instant

class Converters {
    @TypeConverter
    fun trackingTypeToKey(type: com.loggym.domain.model.TrackingType): String = type.key
    @TypeConverter
    fun keyToTrackingType(key: String): com.loggym.domain.model.TrackingType =
        com.loggym.domain.model.TrackingType.entries.first { it.key == key }

    @TypeConverter
    fun instantToEpochMillis(value: Instant?): Long? = value?.toEpochMilli()

    @TypeConverter
    fun epochMillisToInstant(value: Long?): Instant? = value?.let(Instant::ofEpochMilli)

    @TypeConverter
    fun factorsToText(factors: Map<MuscleGroupId, Int>): String = encodeFactors(factors)

    @TypeConverter
    fun textToFactors(text: String): Map<MuscleGroupId, Int> = decodeFactors(text)

    @TypeConverter
    fun overridesToText(fields: Set<NativeField>): String = encodeOverrides(fields)

    @TypeConverter
    fun textToOverrides(text: String): Set<NativeField> = decodeOverrides(text)

    @TypeConverter
    fun equipmentToKey(equipment: com.loggym.domain.model.Equipment?): String? = equipment?.key

    @TypeConverter
    fun keyToEquipment(key: String?): com.loggym.domain.model.Equipment? = com.loggym.domain.model.Equipment.fromKey(key)

    @TypeConverter
    fun loadModeToKey(mode: com.loggym.domain.model.LoadMode?): String? = mode?.key

    @TypeConverter
    fun keyToLoadMode(key: String?): com.loggym.domain.model.LoadMode? = com.loggym.domain.model.LoadMode.fromKey(key)

    @TypeConverter
    fun muscleGroupToKey(group: MuscleGroupId?): String? = group?.key

    @TypeConverter
    fun keyToMuscleGroup(key: String?): MuscleGroupId? = key?.let(MuscleGroupId::parse)

    @TypeConverter
    fun traitsToText(traits: com.loggym.domain.model.VariationTraits): String = traits.encode()

    @TypeConverter
    fun textToTraits(text: String): com.loggym.domain.model.VariationTraits = com.loggym.domain.model.VariationTraits.decode(text)

    companion object {
        /** `back=100,biceps=50`, em ordem estável para que a mesma associação gere sempre o mesmo texto. */
        fun encodeFactors(factors: Map<MuscleGroupId, Int>): String =
            factors.entries.sortedWith { a, b -> MuscleGroupId.order.compare(a.key, b.key) }.joinToString(",") { "${it.key.key}=${it.value}" }

        fun decodeFactors(text: String): Map<MuscleGroupId, Int> = text.split(',').mapNotNull { entry ->
            val group = MuscleGroupId.parse(entry.substringBefore('=')) ?: return@mapNotNull null
            entry.substringAfter('=', "").toIntOrNull()?.takeIf { it in 0..MuscleParticipations.FULL }?.let { group to it }
        }.toMap()

        fun encodeOverrides(fields: Set<NativeField>): String = fields.sorted().joinToString(",") { it.key }

        fun decodeOverrides(text: String): Set<NativeField> =
            text.split(',').mapNotNull { key -> NativeField.entries.firstOrNull { it.key == key } }.toSet()

        /** Formato só com as chaves, dos hashes publicados do catálogo e do banco e dos backups anteriores à S21. */
        fun encodeMuscleGroups(groups: Set<MuscleGroup>): String =
            groups.sortedBy { it.ordinal }.joinToString(",") { it.key }
    }
}
