package com.loggym.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.loggym.data.seed.NativeExercises
import com.loggym.domain.model.NativeField

/**
 * Até o esquema 16, equipamento e execução dos treinos feitos acompanhavam o cadastro a cada abertura (0.6.1 e UX-FB-14). Da v17 em
 * diante, um treino concluído guarda o que valia no dia. Roda uma única vez por banco ou arquivo antigo, para que ele entre na regra
 * nova com os mesmos volumes que o app já mostrava.
 */
internal object HistoryVariationAlignment {
    private class Row(val id: Long, val key: String?, val overrides: Set<NativeField>, val equipment: String?, val unilateral: Boolean, val alternating: Boolean)

    fun run(db: SupportSQLiteDatabase) {
        db.query("SELECT id, native_key, overrides, equipment, is_unilateral, is_alternating FROM exercises").use { c ->
            buildList { while (c.moveToNext()) add(Row(c.getLong(0), if (c.isNull(1)) null else c.getString(1), Converters.decodeOverrides(c.getString(2)),
                if (c.isNull(3)) null else c.getString(3), c.getInt(4) != 0, c.getInt(5) != 0)) }
        }.forEach { row ->
            val native = row.key?.let(NativeExercises.byKey::get)
            // Um banco muito antigo ainda não recebeu o equipamento do catálogo: a sincronização só roda depois.
            val equipment = if (native == null || NativeField.EQUIPMENT in row.overrides) row.equipment else native.equipment?.key
            val fromCatalog = native.takeUnless { NativeField.EXECUTION in row.overrides }
            val unilateral = if (fromCatalog?.isUnilateral ?: row.unilateral) 1 else 0
            val alternating = if (fromCatalog?.isAlternating ?: row.alternating) 1 else 0
            db.execSQL("""UPDATE session_exercises SET is_unilateral = ?1, is_alternating = ?2, equipment = ?3 WHERE exercise_id = ?4
                AND (is_unilateral <> ?1 OR is_alternating <> ?2 OR equipment IS NOT ?3)""", arrayOf<Any?>(unilateral, alternating, equipment, row.id))
        }
    }
}
