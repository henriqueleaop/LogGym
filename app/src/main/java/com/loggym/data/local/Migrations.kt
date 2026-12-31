package com.loggym.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

/** Preserves v1 installations, including drafts and completed sessions. */
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("""ALTER TABLE exercises ADD COLUMN tracking_type TEXT NOT NULL DEFAULT 'WEIGHT_REPS'""")
        db.execSQL("""ALTER TABLE session_sets ADD COLUMN duration_seconds INTEGER""")
        db.execSQL("""CREATE TABLE IF NOT EXISTS `workout_exercises_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `workout_id` INTEGER NOT NULL, `exercise_id` INTEGER NOT NULL, `position` INTEGER NOT NULL, `target_sets` INTEGER NOT NULL, `rep_min` INTEGER, `rep_max` INTEGER, `rest_seconds` INTEGER NOT NULL, `target_duration_seconds` INTEGER, FOREIGN KEY(`workout_id`) REFERENCES `workouts`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE , FOREIGN KEY(`exercise_id`) REFERENCES `exercises`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )""")
        db.execSQL("""INSERT INTO `workout_exercises_new` (`id`, `workout_id`, `exercise_id`, `position`, `target_sets`, `rep_min`, `rep_max`, `rest_seconds`) SELECT `id`, `workout_id`, `exercise_id`, `position`, `target_sets`, `rep_min`, `rep_max`, `rest_seconds` FROM `workout_exercises`""")
        db.execSQL("""DROP TABLE `workout_exercises`""")
        db.execSQL("""ALTER TABLE `workout_exercises_new` RENAME TO `workout_exercises`""")
        db.execSQL("""CREATE INDEX IF NOT EXISTS `index_workout_exercises_workout_id` ON `workout_exercises` (`workout_id`)""")
        db.execSQL("""CREATE INDEX IF NOT EXISTS `index_workout_exercises_exercise_id` ON `workout_exercises` (`exercise_id`)""")
        db.execSQL("""CREATE TEMP TABLE session_sets_backup AS SELECT * FROM session_sets""")
        db.execSQL("""CREATE TABLE IF NOT EXISTS `session_exercises_new` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `session_id` INTEGER NOT NULL, `exercise_id` INTEGER, `exercise_name` TEXT NOT NULL, `muscle_groups` TEXT NOT NULL, `position` INTEGER NOT NULL, `target_sets` INTEGER NOT NULL, `rep_min` INTEGER, `rep_max` INTEGER, `rest_seconds` INTEGER NOT NULL, `target_duration_seconds` INTEGER, `tracking_type` TEXT NOT NULL DEFAULT 'WEIGHT_REPS', FOREIGN KEY(`session_id`) REFERENCES `sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )""")
        db.execSQL("""INSERT INTO `session_exercises_new` (`id`, `session_id`, `exercise_id`, `exercise_name`, `muscle_groups`, `position`, `target_sets`, `rep_min`, `rep_max`, `rest_seconds`) SELECT `id`, `session_id`, `exercise_id`, `exercise_name`, `muscle_groups`, `position`, `target_sets`, `rep_min`, `rep_max`, `rest_seconds` FROM `session_exercises`""")
        db.execSQL("""DROP TABLE `session_exercises`""")
        db.execSQL("""ALTER TABLE `session_exercises_new` RENAME TO `session_exercises`""")
        db.execSQL("""CREATE INDEX IF NOT EXISTS `index_session_exercises_session_id` ON `session_exercises` (`session_id`)""")
        db.execSQL("""CREATE INDEX IF NOT EXISTS `index_session_exercises_exercise_id` ON `session_exercises` (`exercise_id`)""")
        db.execSQL("""INSERT OR REPLACE INTO session_sets SELECT * FROM session_sets_backup""")
        db.execSQL("""DROP TABLE session_sets_backup""")
    }
}

/**
 * S16: séries de tempo com cronômetro, unilateral e cor da divisão. Somente colunas novas com default
 * ou nulas: nenhum dado existente muda (nulo continua nulo, zero continua zero).
 */
val MIGRATION_4_5 = object : Migration(4, 5) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `is_unilateral` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `session_exercises` ADD COLUMN `is_unilateral` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `session_sets` ADD COLUMN `sides_split` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `session_sets` ADD COLUMN `weight_kg_right` REAL")
        db.execSQL("ALTER TABLE `session_sets` ADD COLUMN `reps_right` INTEGER")
        db.execSQL("ALTER TABLE `session_sets` ADD COLUMN `duration_seconds_right` INTEGER")
        db.execSQL("ALTER TABLE `sessions` ADD COLUMN `set_timer_set_id` INTEGER")
        db.execSQL("ALTER TABLE `sessions` ADD COLUMN `set_timer_started_at` INTEGER")
        db.execSQL("ALTER TABLE `sessions` ADD COLUMN `set_timer_target_seconds` INTEGER")
        db.execSQL("ALTER TABLE `sessions` ADD COLUMN `workout_color` INTEGER")
        db.execSQL("ALTER TABLE `workouts` ADD COLUMN `color` INTEGER")
    }
}

/** 0.6.1: anotação por exercício do treino. Coluna nula: nenhum dado existente muda. */
val MIGRATION_5_6 = object : Migration(5, 6) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `session_exercises` ADD COLUMN `note` TEXT")
    }
}

/** S15: marcação de registro parcial; sessões existentes ficam completas. */
val MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `sessions` ADD COLUMN `is_partial` INTEGER NOT NULL DEFAULT 0")
    }
}

/** Journal pequeno; dados de negócio e referências históricas permanecem inalterados. */
val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
    override fun migrate(db: androidx.sqlite.db.SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `restore_journal` (`id` INTEGER NOT NULL, `operation_id` TEXT NOT NULL, `undo_sha256` TEXT NOT NULL, `phase` TEXT NOT NULL, `protocol_version` INTEGER NOT NULL, PRIMARY KEY(`id`))")
    }
}

/**
 * UX-FB-13/14/15: variações do exercício, grupo principal, descanso entre lados e preenchimento por exercício.
 * Somente colunas novas, nulas ou com default neutro; a sincronização do catálogo marca os nativos ao abrir o banco.
 */
val MIGRATION_6_7 = object : Migration(6, 7) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `equipment` TEXT")
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `is_alternating` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `primary_group` TEXT")
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `prefill_override` INTEGER")
        db.execSQL("ALTER TABLE `workout_exercises` ADD COLUMN `side_rest_seconds` INTEGER")
        db.execSQL("ALTER TABLE `session_exercises` ADD COLUMN `equipment` TEXT")
        db.execSQL("ALTER TABLE `session_exercises` ADD COLUMN `is_alternating` INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE `session_exercises` ADD COLUMN `side_rest_seconds` INTEGER")
        db.execSQL("ALTER TABLE `sessions` ADD COLUMN `set_timer_switch_seconds` INTEGER")
        db.execSQL("ALTER TABLE `sessions` ADD COLUMN `rest_between_sides` INTEGER NOT NULL DEFAULT 0")
    }
}

/**
 * S18: confirmação explícita por lado e origem do descanso. Só colunas nulas: série unilateral concluída continua
 * significando os dois lados confirmados, e série pendente começa sem lado confirmado, mesmo com valores preenchidos.
 */
val MIGRATION_7_8 = object : Migration(7, 8) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `session_sets` ADD COLUMN `confirmed_side` TEXT")
        db.execSQL("ALTER TABLE `sessions` ADD COLUMN `rest_set_id` INTEGER")
        db.execSQL("ALTER TABLE `sessions` ADD COLUMN `set_timer_side` TEXT")
    }
}

/** S19: só a tabela dos contadores; os gatilhos são instalados a cada abertura ([BackupRevisionTriggers]). */
val MIGRATION_8_9 = object : Migration(8, 9) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `backup_revision` (`id` INTEGER NOT NULL, `catalog` INTEGER NOT NULL DEFAULT 0, `history` INTEGER NOT NULL DEFAULT 0, `finished` INTEGER NOT NULL DEFAULT 0, PRIMARY KEY(`id`))")
    }
}

/**
 * UX-FB-25: a cor da divisão passa de índice da paleta (ou nulo = automática) para RGB, nas mesmas colunas.
 * Cada divisão e treino recebe exatamente a cor que exibia; nenhuma coluna muda.
 */
val MIGRATION_9_10 = object : Migration(9, 10) {
    override fun migrate(db: SupportSQLiteDatabase) = LegacyWorkoutColorConversion.convert(db)
}

/**
 * S21 (UX-FB-21/22/23): grupos personalizados, fatores e campos alterados dos nativos. Nenhum grupo é inventado; os
 * fatores padrão e o principal vêm do que cada registro já guardava ([LegacyMuscleGroupConversion]).
 */
val MIGRATION_10_11 = object : Migration(10, 11) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `custom_muscle_groups` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `key` TEXT NOT NULL, `name` TEXT NOT NULL, `is_archived` INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_custom_muscle_groups_key` ON `custom_muscle_groups` (`key`)")
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `overrides` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `session_exercises` ADD COLUMN `primary_group` TEXT")
        LegacyMuscleGroupConversion.convert(db)
    }
}

/**
 * UX-FB-34/35: planejado de cada treino, hora de conclusão das séries e grupo principal dos subgrupos personalizados.
 * Nada é deduzido para o que já existia: treinos antigos e o rascunho aberto ficam sem o dado.
 */
val MIGRATION_11_12 = object : Migration(11, 12) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `session_planned_exercises` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `session_id` INTEGER NOT NULL, `exercise_id` INTEGER NOT NULL, `exercise_name` TEXT NOT NULL, `muscle_groups` TEXT NOT NULL, `primary_group` TEXT, `position` INTEGER NOT NULL, `tracking_type` TEXT NOT NULL, `target_sets` INTEGER NOT NULL, `rep_min` INTEGER, `rep_max` INTEGER, `target_duration_seconds` INTEGER, FOREIGN KEY(`session_id`) REFERENCES `sessions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_session_planned_exercises_session_id` ON `session_planned_exercises` (`session_id`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_session_planned_exercises_exercise_id` ON `session_planned_exercises` (`exercise_id`)")
        db.execSQL("ALTER TABLE `session_exercises` ADD COLUMN `planned_id` INTEGER")
        db.execSQL("ALTER TABLE `session_sets` ADD COLUMN `completed_at` INTEGER")
        db.execSQL("ALTER TABLE `custom_muscle_groups` ADD COLUMN `parent_key` TEXT")
    }
}

/** UX-FB-40: versões do plano ativo. A inicial é o plano ativo de agora; o que valia antes não é deduzido. */
val MIGRATION_12_13 = object : Migration(12, 13) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `plan_versions` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `plan_id` INTEGER NOT NULL, `plan_name` TEXT NOT NULL, `started_at` INTEGER NOT NULL, `ended_at` INTEGER, `is_baseline` INTEGER NOT NULL DEFAULT 0)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_plan_versions_started_at` ON `plan_versions` (`started_at`)")
        db.execSQL("CREATE TABLE IF NOT EXISTS `plan_version_exercises` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `version_id` INTEGER NOT NULL, `exercise_id` INTEGER NOT NULL, `exercise_name` TEXT NOT NULL, `muscle_groups` TEXT NOT NULL, `primary_group` TEXT, `target_sets` INTEGER NOT NULL, FOREIGN KEY(`version_id`) REFERENCES `plan_versions`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_plan_version_exercises_version_id_exercise_id` ON `plan_version_exercises` (`version_id`, `exercise_id`)")
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_plan_version_exercises_exercise_id` ON `plan_version_exercises` (`exercise_id`)")
        PlanVersionBaseline.create(db, System.currentTimeMillis())
    }
}

/** UX-FB-30: exercícios pai. Cada exercício ganha pai e tipo; ids, nomes, históricos e planos não mudam. */
val MIGRATION_13_14 = object : Migration(13, 14) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `custom_exercise_bases` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `key` TEXT NOT NULL, `name` TEXT NOT NULL)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_custom_exercise_bases_key` ON `custom_exercise_bases` (`key`)")
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `base_key` TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `variation_key` TEXT")
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `variation_name` TEXT")
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `in_library` INTEGER NOT NULL DEFAULT 0")
        ExerciseBaseConversion.convert(db)
    }
}

/** UX-FB-42: observação do exercício pai. Nada muda nos dados que já existiam. */
val MIGRATION_14_15 = object : Migration(14, 15) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `exercise_base_notes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `base_key` TEXT NOT NULL, `note` TEXT NOT NULL)")
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS `index_exercise_base_notes_base_key` ON `exercise_base_notes` (`base_key`)")
    }
}

/** UX-FB-48: características da variação. Os tipos que já diziam a pegada viram tipo e característica; ids, nomes, históricos e planos não mudam. */
val MIGRATION_15_16 = object : Migration(15, 16) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `traits` TEXT NOT NULL DEFAULT ''")
        ExerciseBaseConversion.separateTraits(db)
    }
}

/**
 * UX-FB-60: jeito de anotar a carga, no cadastro e em cada treino. Nulo é o que sempre valeu, então nenhum total muda. Equipamento e
 * execução dos treinos feitos são acertados pela última vez e deixam de acompanhar o cadastro.
 */
val MIGRATION_16_17 = object : Migration(16, 17) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE `exercises` ADD COLUMN `load_mode` TEXT")
        db.execSQL("ALTER TABLE `session_exercises` ADD COLUMN `load_mode` TEXT")
        HistoryVariationAlignment.run(db)
    }
}
