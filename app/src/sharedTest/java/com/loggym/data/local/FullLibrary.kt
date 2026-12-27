package com.loggym.data.local

import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.loggym.data.seed.NativeExercise
import com.loggym.data.seed.NativeExercises

/**
 * UX-FB-30: o app só grava as variações em uso ou salvas. Para os testes que precisam de vários nativos prontos, grava como
 * salvas todas as que a biblioteca tinha antes da v6, o que também permite gerar arquivos de versões antigas.
 */
object FullLibrary {
    val natives: List<NativeExercise> = NativeExercises.all.filter { it.catalogVersion <= 7 && (it.retiredSince == null || it.retiredSince!! > 5) }

    fun insert(db: SupportSQLiteDatabase, native: NativeExercise, inLibrary: Boolean = true) = db.execSQL(
        """
        INSERT INTO exercises (name, muscle_groups, description, is_custom, native_key, tracking_type, is_unilateral,
            is_alternating, equipment, primary_group, base_key, variation_key, in_library) VALUES (?, ?, ?, 0, ?, ?, ?, ?, ?, ?, ?, ?, ?)
        """.trimIndent(),
        arrayOf<Any?>(native.name, Converters.encodeFactors(native.muscles.factors), native.description, native.key, native.trackingType.key,
            if (native.isUnilateral) 1 else 0, if (native.isAlternating) 1 else 0, native.equipment?.key, native.primaryGroup.key,
            native.catalog.parentKey, native.catalog.type.key, if (inLibrary) 1 else 0),
    )

    class Callback : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) = natives.forEach { insert(db, it) }
    }
}
