package com.loggym.data.local

import androidx.room.TypeConverter
import com.loggym.domain.model.MuscleGroup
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
    fun muscleGroupsToKeys(groups: Set<MuscleGroup>): String = encodeMuscleGroups(groups)

    @TypeConverter
    fun keysToMuscleGroups(keys: String): Set<MuscleGroup> =
        keys.split(',').mapNotNull { MuscleGroup.fromKey(it.trim()) }.toSet()

    @TypeConverter
    fun equipmentToKey(equipment: com.loggym.domain.model.Equipment?): String? = equipment?.key

    @TypeConverter
    fun keyToEquipment(key: String?): com.loggym.domain.model.Equipment? = com.loggym.domain.model.Equipment.fromKey(key)

    @TypeConverter
    fun muscleGroupToKey(group: MuscleGroup?): String? = group?.key

    @TypeConverter
    fun keyToMuscleGroup(key: String?): MuscleGroup? = key?.let(MuscleGroup::fromKey)

    companion object {
        /** Ordem estável para que o mesmo conjunto gere sempre o mesmo texto. */
        fun encodeMuscleGroups(groups: Set<MuscleGroup>): String =
            groups.sortedBy { it.ordinal }.joinToString(",") { it.key }
    }
}
