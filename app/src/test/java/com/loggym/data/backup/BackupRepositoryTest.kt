package com.loggym.data.backup

import android.content.Context
import android.content.pm.ProviderInfo
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.loggym.MainDispatcherRule
import com.loggym.awaitFirst
import com.loggym.data.backup.auto.FaultyDocumentsProvider
import com.loggym.data.backup.auto.ProviderBridge
import com.loggym.data.local.*
import com.loggym.FakeUserPreferences
import com.loggym.domain.backup.*
import kotlinx.coroutines.runBlocking
import org.junit.*
import org.junit.Assert.*
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import java.io.File
import java.time.Clock

@RunWith(AndroidJUnit4::class)
class BackupRepositoryTest {
    @get:Rule val main = MainDispatcherRule()
    private lateinit var db: LogGymDatabase
    private lateinit var repository: BackupRepositoryImpl
    private val context get() = ApplicationProvider.getApplicationContext<Context>()
    @Before fun setup() {
        db = Room.inMemoryDatabaseBuilder(context, LogGymDatabase::class.java).addCallback(FullLibrary.Callback()).addCallback(NativeExerciseSeedCallback()).build()
        repository = BackupRepositoryImpl(context, BackupEngine(context, db, FakeUserPreferences(), PersistenceCoordinator(), Clock.systemUTC()))
    }
    @After fun close() { db.close() }
    @Test fun cancellingDestinationReleasesOperationAndDuplicateResultCannotWrite() = runBlocking {
        repository.prepareExport(BackupMode.WITHOUT_HISTORY)
        val ready = repository.state.awaitFirst { it.step == BackupStep.DESTINATION || it.step == BackupStep.ERROR }
        assertEquals(BackupStep.DESTINATION, ready.step)
        val token = ready.token!!
        repository.writeExport(token, null)
        val file = File(context.filesDir, "not-created.loggym")
        repository.writeExport(token, android.net.Uri.fromFile(file).toString())
        assertEquals(BackupStep.IDLE, repository.state.value.step); assertFalse(file.exists())
    }
    /** UX-FB-27: só o nome e o tipo mudam; os dois arquivos restauram, e a extensão não substitui a conferência do conteúdo. */
    @Test fun bothFormatsAreExportedAndImportedByContent() = runBlocking {
        val rows = mutableListOf<List<String>>()
        for (format in BackupFileFormat.entries) for (mode in BackupMode.entries) {
            repository.prepareExport(mode, format)
            val ready = repository.state.awaitFirst { it.step == BackupStep.DESTINATION || it.step == BackupStep.ERROR }
            assertEquals(format, ready.format); assertTrue(ready.filename!!.endsWith(ready.token + format.extension))
            val file = File(context.filesDir, "copia${format.extension}")
            try {
                repository.writeExport(ready.token!!, android.net.Uri.fromFile(file).toString())
                repository.state.awaitFirst { it.step == BackupStep.SUCCESS }
                if (mode == BackupMode.FULL) rows += file.readLines().drop(1).dropLast(1)
                repository.validateImport(android.net.Uri.fromFile(file).toString())
                assertEquals(mode, repository.state.awaitFirst { it.step == BackupStep.PREVIEW || it.step == BackupStep.ERROR }.summary?.mode)
                repository.cancel()
                file.writeText(file.readText().replaceFirst("\"exercises\"", "\"exercicio\""))
                repository.validateImport(android.net.Uri.fromFile(file).toString())
                assertEquals(BackupFailure.OPERATION, repository.state.awaitFirst { it.step == BackupStep.ERROR }.error)
            } finally { file.delete() }
        }
        assertEquals(rows[0], rows[1])
    }
    /** A sobra do arquivo anterior ficaria depois do rodapé, e a importação recusaria o backup. */
    @Test fun exportingOverALargerFileLeavesNothingOfItBehind() = runBlocking {
        val file = File(context.filesDir, "existente.loggym").apply { writeText("conteúdo antigo\n".repeat(50_000)) }
        try {
            val old = file.length()
            repository.prepareExport(BackupMode.FULL)
            val ready = repository.state.awaitFirst { it.step == BackupStep.DESTINATION || it.step == BackupStep.ERROR }
            repository.writeExport(ready.token!!, android.net.Uri.fromFile(file).toString())
            repository.state.awaitFirst { it.step == BackupStep.SUCCESS }
            assertTrue(file.length() < old)
            assertFalse(file.readText().contains("conteúdo antigo"))
            repository.validateImport(android.net.Uri.fromFile(file).toString())
            assertEquals(BackupMode.FULL, repository.state.awaitFirst { it.step == BackupStep.PREVIEW || it.step == BackupStep.ERROR }.summary?.mode)
        } finally { file.delete() }
    }
    @Test fun exportReportsFailureWhenTheDestinationKeepsTheOldEnding() = runBlocking {
        val folder = File(context.filesDir, "destino").apply { deleteRecursively(); mkdirs() }
        val document = android.provider.DocumentsContract.buildDocumentUri("com.loggym.test.export", "meu.loggym").toString()
        Robolectric.buildContentProvider(ProviderBridge::class.java).create(ProviderInfo().apply {
            authority = "com.loggym.test.export"; exported = true; grantUriPermissions = true
            readPermission = android.Manifest.permission.MANAGE_DOCUMENTS; writePermission = android.Manifest.permission.MANAGE_DOCUMENTS
        })
        try {
            for (ignoreTruncate in listOf(false, true)) {
                FaultyDocumentsProvider.reset(folder); FaultyDocumentsProvider.ignoreTruncate = ignoreTruncate
                File(folder, "meu.loggym").writeText("conteúdo antigo\n".repeat(50_000))
                repository.prepareExport(BackupMode.FULL)
                val ready = repository.state.awaitFirst { it.step == BackupStep.DESTINATION || it.step == BackupStep.ERROR }
                repository.writeExport(ready.token!!, document)
                val end = repository.state.awaitFirst { it.step == BackupStep.SUCCESS || it.step == BackupStep.ERROR }
                assertEquals("ignora truncar: $ignoreTruncate", if (ignoreTruncate) BackupStep.ERROR else BackupStep.SUCCESS, end.step)
            }
        } finally { folder.deleteRecursively() }
    }
    @Test fun invalidImportReportsFailureWithoutPublishingPreview() = runBlocking {
        val source = File(context.filesDir, "invalid.loggym").apply { writeText("invalid") }
        try {
            repository.validateImport(android.net.Uri.fromFile(source).toString())
            val result = repository.state.awaitFirst { it.step == BackupStep.ERROR }
            assertEquals(BackupFailure.OPERATION, result.error); assertNull(result.summary)
            assertTrue(source.exists())
        } finally { source.delete() }
    }
    @Test fun publicV1ReportsTypedIncompatibilityAndKeepsTheSourceAndLocalData() = runBlocking {
        val source = File(context.filesDir, "old-version.loggym")
        try {
            repository.prepareExport(BackupMode.FULL)
            val ready = repository.state.awaitFirst { it.step == BackupStep.DESTINATION || it.step == BackupStep.ERROR }
            assertEquals(BackupStep.DESTINATION, ready.step)
            repository.writeExport(ready.token!!, android.net.Uri.fromFile(source).toString())
            repository.state.awaitFirst { it.step == BackupStep.SUCCESS }
            source.writeBytes(rewriteBackupHeader(source.readBytes(), ::s5Header))
            val before = db.exerciseDao().getAll()
            repository.validateImport(android.net.Uri.fromFile(source).toString())
            assertEquals(BackupFailure.INCOMPATIBLE_VERSION, repository.state.awaitFirst { it.step == BackupStep.ERROR }.error)
            assertEquals(before, db.exerciseDao().getAll()); assertTrue(source.exists())
        } finally { source.delete() }
    }
}
