package com.loggym.data.local

import androidx.sqlite.db.SupportSQLiteDatabase
import com.loggym.data.backup.BackupColumns

/**
 * S19: gatilhos que contam as alterações salvas, na própria transação de cada uma. Cobrem qualquer origem (telas,
 * sincronização do catálogo, exclusão em cascata, restauração) sem depender de cada repositório avisar.
 * Uma atualização que não muda nenhuma coluna exportada não conta.
 */
object BackupRevisionTriggers {
    private val catalogTables = setOf("exercises", "plans", "workouts", "workout_exercises")

    private val statements: Map<String, String> = buildMap {
        BackupColumns.all.forEach { (table, columns) ->
            val counter = if (table in catalogTables) "catalog" else "history"
            val changed = columns.joinToString(" OR ") { "OLD.`${it.name}` IS NOT NEW.`${it.name}`" }
            listOf("INSERT" to "", "DELETE" to "", "UPDATE" to " WHEN $changed").forEach { (event, condition) ->
                val name = "backup_revision_${table}_${event.lowercase()}"
                put(name, "CREATE TRIGGER `$name` AFTER $event ON `$table`$condition " +
                    "BEGIN UPDATE backup_revision SET $counter = $counter + 1 WHERE id = 1; END")
            }
        }
        val finished = "backup_revision_sessions_finished"
        put(finished, "CREATE TRIGGER `$finished` AFTER UPDATE ON `sessions` " +
            "WHEN NEW.status = 'COMPLETED' AND OLD.status <> 'COMPLETED' " +
            "BEGIN UPDATE backup_revision SET finished = finished + 1 WHERE id = 1; END")
    }

    /** A cada abertura: recria só o que falta ou mudou, inclusive após uma migração refazer uma tabela. */
    fun install(db: SupportSQLiteDatabase) {
        db.execSQL("INSERT OR IGNORE INTO backup_revision (id) VALUES (1)")
        val current = buildMap {
            db.query("SELECT name, sql FROM sqlite_master WHERE type = 'trigger' AND name LIKE 'backup_revision_%'").use { c ->
                while (c.moveToNext()) put(c.getString(0), c.getString(1))
            }
        }
        (current.keys - statements.keys).forEach { db.execSQL("DROP TRIGGER `$it`") }
        statements.forEach { (name, sql) ->
            if (current[name] == sql) return@forEach
            db.execSQL("DROP TRIGGER IF EXISTS `$name`")
            db.execSQL(sql)
        }
    }
}

class BackupRevisionCallback : androidx.room.RoomDatabase.Callback() {
    override fun onOpen(db: SupportSQLiteDatabase) {
        super.onOpen(db)
        BackupRevisionTriggers.install(db)
    }
}
