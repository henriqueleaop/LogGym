package com.loggym.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.loggym.domain.model.MuscleGroup
import com.loggym.domain.model.MuscleParticipations

/**
 * UX-FB-23: dá fator aos grupos gravados só pela chave (`back,biceps` vira `back=100,biceps=50`). Usada pela migração
 * 10→11 e pela importação de backups até a v9, depois de inserir as linhas. O principal gravado prevalece; sem ele,
 * vale o que o app já exibia. Registros sem grupo continuam sem grupo.
 */
object LegacyMuscleGroupConversion {
    fun convert(db: SupportSQLiteDatabase) {
        for (table in listOf("exercises", "session_exercises")) {
            val combinations = db.query("SELECT DISTINCT muscle_groups, primary_group FROM `$table`").use { c ->
                buildList { while (c.moveToNext()) add(c.getString(0) to if (c.isNull(1)) null else c.getString(1)) }
            }
            combinations.forEach { (groups, primary) ->
                val muscles = MuscleParticipations.defaults(
                    groups.split(',').mapNotNull { MuscleGroup.fromKey(it.trim()) }.toSet(), primary?.let(MuscleGroup::fromKey))
                db.execSQL("UPDATE `$table` SET muscle_groups = ?, primary_group = ? WHERE muscle_groups = ? AND primary_group IS ?",
                    arrayOf<Any?>(Converters.encodeFactors(muscles.factors), muscles.primary?.key, groups, primary))
            }
        }
    }
}
