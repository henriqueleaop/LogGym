package com.loggym.data.local

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

val testContext: Context get() = ApplicationProvider.getApplicationContext()

val fixedClock: Clock = Clock.fixed(Instant.parse("2026-01-01T10:00:00Z"), ZoneOffset.UTC)

/** Banco em memória com todas as variações do catálogo salvas ([FullLibrary]); sem [full], como o app o cria. */
fun inMemoryDatabase(full: Boolean = true): LogGymDatabase =
    Room.inMemoryDatabaseBuilder(testContext, LogGymDatabase::class.java)
        .apply { if (full) addCallback(FullLibrary.Callback()) }
        .addCallback(BackupRevisionCallback())
        .addCallback(NativeExerciseSeedCallback())
        .build()

/** Banco em arquivo, para cenários que precisam fechar e reabrir o banco. */
fun fileDatabase(name: String): LogGymDatabase =
    Room.databaseBuilder(testContext, LogGymDatabase::class.java, name)
        .addCallback(BackupRevisionCallback())
        .addCallback(NativeExerciseSeedCallback())
        .build()
