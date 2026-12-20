package com.loggym.data.backup

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive

/**
 * Esquema lógico: mapeamento explícito, nunca nomes SQL fornecidos pelo arquivo.
 * S15: [Column.since] indica a versão de backup que introduziu a coluna; arquivos anteriores
 * são aceitos e recebem [Column.default], sem cortar a compatibilidade com versões antigas.
 * O undo privado legado (v1) tem as mesmas colunas da v2.
 */
object BackupColumns {
    data class Column(val name: String, val type: String, val nullable: Boolean, val since: Int = 2, val default: JsonElement? = null)
    val all = mapOf(
        "exercises" to listOf(Column("id", "INTEGER", false), Column("name", "TEXT", false), Column("muscle_groups", "TEXT", false), Column("description", "TEXT", true), Column("user_note", "TEXT", true), Column("is_custom", "INTEGER", false), Column("native_key", "TEXT", true), Column("tracking_type", "TEXT", false), Column("is_unilateral", "INTEGER", false, since = 4, default = JsonPrimitive(0)), Column("equipment", "TEXT", true, since = 6, default = JsonNull), Column("is_alternating", "INTEGER", false, since = 6, default = JsonPrimitive(0)), Column("primary_group", "TEXT", true, since = 6, default = JsonNull), Column("prefill_override", "INTEGER", true, since = 6, default = JsonNull)),
        "plans" to listOf(Column("id", "INTEGER", false), Column("name", "TEXT", false), Column("is_active", "INTEGER", false), Column("template_key", "TEXT", true), Column("created_at", "INTEGER", false)),
        "workouts" to listOf(Column("id", "INTEGER", false), Column("plan_id", "INTEGER", false), Column("name", "TEXT", false), Column("position", "INTEGER", false), Column("color", "INTEGER", true, since = 4, default = JsonNull)),
        "workout_exercises" to listOf(Column("id", "INTEGER", false), Column("workout_id", "INTEGER", false), Column("exercise_id", "INTEGER", false), Column("position", "INTEGER", false), Column("target_sets", "INTEGER", false), Column("rep_min", "INTEGER", true), Column("rep_max", "INTEGER", true), Column("target_duration_seconds", "INTEGER", true), Column("rest_seconds", "INTEGER", false), Column("side_rest_seconds", "INTEGER", true, since = 6, default = JsonNull)),
        "sessions" to listOf(Column("id", "INTEGER", false), Column("status", "TEXT", false), Column("source_plan_id", "INTEGER", true), Column("plan_name", "TEXT", false), Column("source_workout_id", "INTEGER", true), Column("workout_name", "TEXT", false), Column("started_at", "INTEGER", false), Column("finished_at", "INTEGER", true), Column("rest_started_at", "INTEGER", true), Column("rest_ends_at", "INTEGER", true), Column("is_partial", "INTEGER", false, since = 3, default = JsonPrimitive(0)), Column("set_timer_set_id", "INTEGER", true, since = 4, default = JsonNull), Column("set_timer_started_at", "INTEGER", true, since = 4, default = JsonNull), Column("set_timer_target_seconds", "INTEGER", true, since = 4, default = JsonNull), Column("workout_color", "INTEGER", true, since = 4, default = JsonNull), Column("set_timer_switch_seconds", "INTEGER", true, since = 6, default = JsonNull), Column("rest_between_sides", "INTEGER", false, since = 6, default = JsonPrimitive(0))),
        "session_exercises" to listOf(Column("id", "INTEGER", false), Column("session_id", "INTEGER", false), Column("exercise_id", "INTEGER", true), Column("exercise_name", "TEXT", false), Column("muscle_groups", "TEXT", false), Column("position", "INTEGER", false), Column("target_sets", "INTEGER", false), Column("rep_min", "INTEGER", true), Column("rep_max", "INTEGER", true), Column("target_duration_seconds", "INTEGER", true), Column("rest_seconds", "INTEGER", false), Column("tracking_type", "TEXT", false), Column("is_unilateral", "INTEGER", false, since = 4, default = JsonPrimitive(0)), Column("note", "TEXT", true, since = 5, default = JsonNull), Column("equipment", "TEXT", true, since = 6, default = JsonNull), Column("is_alternating", "INTEGER", false, since = 6, default = JsonPrimitive(0)), Column("side_rest_seconds", "INTEGER", true, since = 6, default = JsonNull)),
        "session_sets" to listOf(Column("id", "INTEGER", false), Column("session_exercise_id", "INTEGER", false), Column("position", "INTEGER", false), Column("weight_kg", "REAL", true), Column("reps", "INTEGER", true), Column("duration_seconds", "INTEGER", true), Column("is_completed", "INTEGER", false), Column("sides_split", "INTEGER", false, since = 4, default = JsonPrimitive(0)), Column("weight_kg_right", "REAL", true, since = 4, default = JsonNull), Column("reps_right", "INTEGER", true, since = 4, default = JsonNull), Column("duration_seconds_right", "INTEGER", true, since = 4, default = JsonNull))
    )
}
